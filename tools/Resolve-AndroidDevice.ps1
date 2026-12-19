function Resolve-AndroidDevice {
    param([string]$AdbCommand, [string]$HardwareSerial)
    if ([string]::IsNullOrWhiteSpace($HardwareSerial)) { throw 'Identite du telephone manquante.' }
    $devices = @(& $AdbCommand devices)
    if ($LASTEXITCODE -ne 0) { throw 'Impossible de lister les appareils ADB.' }
    $candidates = @()
    foreach ($line in $devices) {
        if ($line -match '^(\S+)\s+device\s*$') {
            $connection = $Matches[1]
            $identity = @(& $AdbCommand -s $connection shell getprop ro.serialno)
            if ($LASTEXITCODE -eq 0 -and ($identity -join '').Trim() -ceq $HardwareSerial) {
                $candidates += $connection
            }
        }
    }
    if ($candidates.Count -ne 1) {
        throw 'ASUS cible absent, non autorise ou connexions multiples. Garder une seule connexion ADB vers ce telephone.'
    }
    return $candidates[0]
}

function Assert-AndroidUnlocked($AdbCommand, $Device) {
    $policy = (& $AdbCommand -s $Device shell dumpsys window policy) -join "`n"
    if ($LASTEXITCODE -ne 0) { throw 'Impossible de verifier le verrouillage Android.' }
    if ($policy -match '(?m)^\s+showing=true\s*$') {
        throw 'Deverrouiller Android sur ASUS. Si les APK sont deja valides, reprendre avec Play -Phase Device ; aucun code a transmettre.'
    }
}
