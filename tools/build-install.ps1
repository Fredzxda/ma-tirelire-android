param(
    [Parameter(Mandatory = $true)]
    [ValidateNotNullOrEmpty()]
    [string]$DeviceSerial,
    [switch]$Launch,
    [switch]$IncludeDeviceTestApk,
    [string]$Suite,
    [switch]$PlanOnly,
    [switch]$UseValidatedApk,
    [string]$FullReason
)
$ErrorActionPreference = 'Stop'
. ([IO.Path]::Combine($PSScriptRoot, 'Initialize-HarnessModules.ps1'))
. (Join-Path $PSScriptRoot 'Get-ValidationPlan.ps1')
$plan = Get-ValidationPlan -Suite $Suite -FullReason $FullReason
$buildTasks = @(Get-ValidationBuildTasks $plan -IncludeDeviceTestApk:$IncludeDeviceTestApk)
if ($PlanOnly) { $buildTasks | ConvertTo-Json; return }
$adb = Join-Path $env:LOCALAPPDATA 'Android/Sdk/platform-tools/adb.exe'
if (-not (Test-Path -LiteralPath $adb)) { throw 'ADB absent : verifier Android SDK Platform Tools.' }
$state = & $adb -s $DeviceSerial get-state 2>$null
if ($LASTEXITCODE -ne 0 -or "$state".Trim() -ne 'device') {
    throw 'Telephone absent ou non autorise. Verifier le cable et accepter le debogage USB sur le telephone.'
}
$project = Split-Path $PSScriptRoot -Parent
if (-not $UseValidatedApk) { & (Join-Path $PSScriptRoot 'build.ps1') -Tasks $buildTasks }
$apk = Join-Path $project 'app/build/outputs/apk/debug/app-debug.apk'
$metadata = Get-Content -LiteralPath (Join-Path $project 'app/build/outputs/apk/debug/output-metadata.json') -Raw -Encoding UTF8 | ConvertFrom-Json
if ($metadata.applicationId -ne 'org.matirelire.android.demo') {
    throw 'Installation refusee : APK inattendu.'
}
& (Join-Path $PSScriptRoot 'check-dev-version.ps1') -Version $metadata.elements[0].versionName | Out-Null
& $adb -s $DeviceSerial install -r $apk
if ($LASTEXITCODE -ne 0) { throw 'Installation echouee. Aucune desinstallation automatique ne sera tentee.' }
$installed = & $adb -s $DeviceSerial shell dumpsys package org.matirelire.android.demo
if ($LASTEXITCODE -ne 0) { throw 'Impossible de verifier la version installee.' }
$expected = '^\s*versionName=' + [regex]::Escape($metadata.elements[0].versionName) + '\s*$'
if (-not ($installed | Select-String -Pattern $expected)) { throw 'La version installee ne correspond pas a l''APK genere.' }
Write-Output ('Installation verifiee : ' + $metadata.elements[0].versionName)

if ($Launch) {
    $launchResult = @(& $adb -s $DeviceSerial shell am start -W -n org.matirelire.android.demo/org.matirelire.android.MainActivity)
    if ($LASTEXITCODE -ne 0 -or -not ($launchResult | Select-String -Pattern '^Status:\s*ok\s*$')) {
        throw 'Installation reussie mais lancement non confirme.'
    }
    Write-Output 'Lancement confirme sur ASUS.'
}