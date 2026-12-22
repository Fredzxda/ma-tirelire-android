$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'Resolve-AndroidDevice.ps1')

# Fake ADB in memory: no real server, phone, network or installation.
$serial = 'EXPECTED123'
$endpoint = '192.0.2.17:37123'
$service = "adb-$serial-AbC123 _adb-tls-connect._tcp $endpoint"
$count = 0

function Start-Sleep { param([int]$Seconds) } # Simulated time in this test process.
function Reset-Fixture {
    $script:calls = [Collections.Generic.List[string]]::new()
    $script:before = @()
    $script:after = @()
    $script:identities = @{}
    $script:services = @()
    $script:connected = $false
    $script:mdnsDelay = 0
    $script:mdnsExit = 0
    $script:devicesExit = 0
    $script:connectExit = 0
}
function Invoke-FakeAdb {
    $script:calls.Add(($args -join ' '))
    $global:LASTEXITCODE = 0
    switch -Exact ($args[0]) {
        'devices' {
            $global:LASTEXITCODE = $script:devicesExit
            'List of devices attached'
            if ($script:connected) { $script:after } else { $script:before }
        }
        'mdns' {
            if ($args[1] -ne 'services') { throw 'Commande mDNS inattendue' }
            $global:LASTEXITCODE = $script:mdnsExit
            'List of discovered mdns services'
            if ($script:mdnsDelay -gt 0) { $script:mdnsDelay-- } else { $script:services }
        }
        'connect' {
            $script:connected = $true
            $global:LASTEXITCODE = $script:connectExit
            'connected (synthetic)'
        }
        '-s' {
            if (($args[2..4] -join ' ') -ne 'shell getprop ro.serialno') { throw 'Lecture inattendue' }
            $script:identities[$args[1]]
        }
        default { throw 'Commande ADB interdite dans la simulation' }
    }
}
function Assert-Resolved([string]$Expected) {
    $actual = Resolve-AndroidDevice 'Invoke-FakeAdb' $serial
    if ($actual -cne $Expected) { throw 'Connexion resolue inattendue.' }
    $script:count++
}
function Assert-Rejected([string]$Pattern) {
    $rejected = $false
    try { $null = Resolve-AndroidDevice 'Invoke-FakeAdb' $serial }
    catch {
        if ($_.Exception.Message -like $Pattern) { $rejected = $true } else { throw }
    }
    if (-not $rejected) { throw 'Connexion dangereuse acceptee.' }
    $script:count++
}
function Assert-Connections([string[]]$Expected = @()) {
    $actual = @($script:calls | Where-Object { $_ -like 'connect *' })
    if ($actual.Count -ne $Expected.Count -or ($actual -join ';') -cne ($Expected -join ';')) {
        throw 'Tentative de connexion inattendue.'
    }
}

Reset-Fixture
$script:before = @('other device', 'existing device')
$script:identities = @{ other = 'OTHER'; existing = $serial }
Assert-Resolved 'existing'
Assert-Connections
if ($script:calls -contains 'mdns services') { throw 'Discovery alors que la connexion existe.' }

Reset-Fixture
$script:services = @($service, "adb-$serial-AbC123 _adb-tls-pairing._tcp 192.0.2.18:32123",
    'adb-OTHER123-ZzZ456 _adb-tls-connect._tcp 192.0.2.19:37123', "adb-$serial _adb._tcp 192.0.2.20:5555")
$script:after = @('wireless device')
$script:identities = @{ wireless = $serial }
Assert-Resolved 'wireless'
Assert-Connections @("connect $endpoint")

Reset-Fixture
$script:mdnsDelay = 2
$script:services = @($service)
$script:after = @('wireless device')
$script:identities = @{ wireless = $serial }
Assert-Resolved 'wireless'
Assert-Connections @("connect $endpoint")
if (@($script:calls | Where-Object { $_ -eq 'mdns services' }).Count -ne 3) { throw 'Attente mDNS non bornee.' }

Reset-Fixture
$script:services = @($service, "adb-$serial-QwE456 _adb-tls-connect._tcp 192.0.2.18:43123")
Assert-Rejected '*Annonces sans fil ASUS multiples*'
Assert-Connections

Reset-Fixture
$script:services = @("adb-$serial-AbC123 _adb-tls-pairing._tcp $endpoint",
    "adb-${serial}OTHER-AbC123 _adb-tls-connect._tcp $endpoint", "adb-$serial _adb._tcp $endpoint",
    "adb-$serial-AbC123 _adb-tls-connect._tcp 192.0.2.17:65536",
    "adb-$serial-AbC123 _adb-tls-connect._tcp 999.0.2.17:37123",
    "adb-$serial-AbC123 _adb-tls-connect._tcp 127.0.0.1:37123")
Assert-Rejected '*ASUS cible absent*'
Assert-Connections

Reset-Fixture
Assert-Rejected '*ASUS cible absent*'
Assert-Connections
if (@($script:calls | Where-Object { $_ -eq 'mdns services' }).Count -ne 3) { throw 'Discovery sans borne.' }

Reset-Fixture
$script:before = @('usb device','wireless device')
$script:identities = @{ usb = $serial; wireless = $serial }
Assert-Rejected '*Connexions multiples*'
Assert-Connections

Reset-Fixture
$script:services = @($service)
$script:after = @('wrong device')
$script:identities = @{ wrong = 'OTHER' }
Assert-Rejected '*Reconnexion sans fil ASUS non confirmee*'
Assert-Connections @("connect $endpoint")

Reset-Fixture
$script:services = @($service)
$script:after = @('wireless offline')
Assert-Rejected '*Reconnexion sans fil ASUS non confirmee*'
Assert-Connections @("connect $endpoint")

Reset-Fixture
$script:services = @($service)
$script:after = @('usb device','wireless device')
$script:identities = @{ usb = $serial; wireless = $serial }
Assert-Rejected '*Connexions multiples*'
Assert-Connections @("connect $endpoint")

Reset-Fixture
$script:devicesExit = 1
Assert-Rejected '*Impossible de lister les appareils ADB*'
Assert-Connections

Reset-Fixture
$script:mdnsExit = 1
$script:services = @($service)
Assert-Rejected '*ASUS cible absent*'
Assert-Connections

Reset-Fixture
$script:services = @($service)
$script:after = @('wireless device')
$script:connectExit = 1
$script:identities = @{ wireless = $serial }
Assert-Resolved 'wireless' # Concurrent auto-connect, confirmed by its physical identity.
Assert-Connections @("connect $endpoint")

Write-Output "$count scenarios ADB verifies sans appareil ni reseau."
exit 0
