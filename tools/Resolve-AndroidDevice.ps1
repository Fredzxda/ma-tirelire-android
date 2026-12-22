function Get-AndroidDeviceCandidates {
    param([string]$AdbCommand, [string]$HardwareSerial)
    # "adb devices" also starts the local server if necessary.
    $devices = @(& $AdbCommand devices)
    if ($LASTEXITCODE -ne 0) { throw 'Impossible de lister les appareils ADB.' }
    foreach ($line in $devices) {
        if ($line -match '^(\S+)\s+device\s*$') {
            $connection = $Matches[1]
            $identity = @(& $AdbCommand -s $connection shell getprop ro.serialno)
            if ($LASTEXITCODE -eq 0 -and ($identity -join '').Trim() -ceq $HardwareSerial) {
                $connection
            }
        }
    }
}

function Get-AndroidWirelessEndpoints {
    param([string]$AdbCommand, [string]$HardwareSerial)
    # Only the connect service for the exact configured serial, never pairing or legacy TCP.
    $pattern = '^adb-' + [regex]::Escape($HardwareSerial) +
        '-[A-Za-z0-9]+\s+_adb-tls-connect\._tcp\.?\s+((?:\d{1,3}\.){3}\d{1,3}):(\d{1,5})\s*$'
    try { $services = @(& $AdbCommand mdns services 2>$null) } catch { return }
    if ($LASTEXITCODE -ne 0) { return }
    foreach ($line in $services) {
        if ($line -cmatch $pattern) {
            $address = $Matches[1]
            $port = [int]$Matches[2]
            $ip = $null
            if ($port -ge 1 -and $port -le 65535 -and
                [Net.IPAddress]::TryParse($address, [ref]$ip) -and
                $ip.AddressFamily -eq [Net.Sockets.AddressFamily]::InterNetwork -and
                -not [Net.IPAddress]::IsLoopback($ip) -and
                -not $ip.Equals([Net.IPAddress]::Any)) {
                "$($ip.ToString()):$port"
            }
        }
    }
}

function Resolve-AndroidDevice {
    param([string]$AdbCommand, [string]$HardwareSerial)
    if ([string]::IsNullOrWhiteSpace($HardwareSerial)) { throw 'Identite du telephone manquante.' }
    $multiple = 'Connexions multiples vers ASUS. Garder une seule connexion ADB vers ce telephone.'
    $candidates = @(Get-AndroidDeviceCandidates $AdbCommand $HardwareSerial)
    if ($candidates.Count -eq 1) { return $candidates[0] }
    if ($candidates.Count -gt 1) { throw $multiple }

    # The server may not yet have received mDNS announcements after starting.
    # Bounded discovery: no hardcoded address, no pairing, no restart of the server.
    $endpoint = $null
    for ($attempt = 0; $attempt -lt 3; $attempt++) {
        if ($attempt -gt 0) {
            Start-Sleep -Seconds 2
            $candidates = @(Get-AndroidDeviceCandidates $AdbCommand $HardwareSerial)
            if ($candidates.Count -eq 1) { return $candidates[0] }
            if ($candidates.Count -gt 1) { throw $multiple }
        }
        $endpoints = @(Get-AndroidWirelessEndpoints $AdbCommand $HardwareSerial)
        if ($endpoints.Count -gt 1) { throw 'Annonces sans fil ASUS multiples. Connexion automatique refusee.' }
        if ($endpoints.Count -eq 1) {
            $endpoint = $endpoints[0]
            break
        }
    }
    if ($null -eq $endpoint) {
        throw 'ASUS cible absent ou non autorise. Verifier le debogage sans fil, le reseau et l appairage existant.'
    }

    # A successful connect message is not sufficient. Recheck the real hardware
    # identity and uniqueness before any installation or instrumentation.
    # Never log the discovered endpoint or serial.
    try { $null = & $AdbCommand connect $endpoint 2>$null } catch { }
    # Even on an error, a simultaneous auto-connect may have succeeded.
    for ($attempt = 0; $attempt -lt 3; $attempt++) {
        if ($attempt -gt 0) { Start-Sleep -Seconds 2 }
        $candidates = @(Get-AndroidDeviceCandidates $AdbCommand $HardwareSerial)
        if ($candidates.Count -eq 1) { return $candidates[0] }
        if ($candidates.Count -gt 1) { throw $multiple }
    }
    throw 'Reconnexion sans fil ASUS non confirmee. Verifier le debogage sans fil et l appairage existant.'
}

function Assert-AndroidUnlocked($AdbCommand, $Device) {
    $policy = (& $AdbCommand -s $Device shell dumpsys window policy) -join "`n"
    if ($LASTEXITCODE -ne 0) { throw 'Impossible de verifier le verrouillage Android.' }
    if ($policy -match '(?m)^\s+showing=true\s*$') {
        throw 'Deverrouiller Android sur ASUS. Si les APK sont deja valides, reprendre avec Play -Phase Device ; aucun code a transmettre.'
    }
}
