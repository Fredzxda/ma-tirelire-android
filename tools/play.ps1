param(
    [string]$Suite, [switch]$PlanOnly, [string]$FullReason,
    [ValidateSet('All','Validate','Device')][string]$Phase = 'All'
)
$ErrorActionPreference = 'Stop'
. ([IO.Path]::Combine($PSScriptRoot, 'Initialize-HarnessModules.ps1'))
. (Join-Path $PSScriptRoot 'Get-ValidationPlan.ps1')
. (Join-Path $PSScriptRoot 'DeliveryReceipt.ps1')
$plan = Get-ValidationPlan -Suite $Suite -FullReason $FullReason
if ($PlanOnly) { $plan | ConvertTo-Json -Depth 3; return }
$withTests = [bool]$plan.DeviceClasses
$project = Split-Path $PSScriptRoot -Parent
$receipt = Join-Path $project '.gradle/ma-tirelire-validation.json'

if ($Phase -eq 'Device') {
    Assert-DeliveryReceipt $project $receipt $plan
}

if ($Phase -ne 'Validate') {
    $configPath = Join-Path $PSScriptRoot 'device.local.json'
    if (-not (Test-Path -LiteralPath $configPath)) { throw 'Configurer tools/device.local.json pour l ASUS autorise.' }
    $config = Get-Content -LiteralPath $configPath -Raw -Encoding UTF8 | ConvertFrom-Json
    $adb = Join-Path $env:LOCALAPPDATA 'Android/Sdk/platform-tools/adb.exe'
    if (-not (Test-Path -LiteralPath $adb)) { throw 'Android SDK Platform Tools absent.' }
    . (Join-Path $PSScriptRoot 'Resolve-AndroidDevice.ps1')
    $connection = Resolve-AndroidDevice -AdbCommand $adb -HardwareSerial $config.hardwareSerial
    if ($withTests) { Assert-AndroidUnlocked $adb $connection }
}

if ($Phase -ne 'Device') {
    if (Test-Path -LiteralPath $receipt) { Remove-Item -LiteralPath $receipt }
    $before = Get-DeliverySourceState $project
    $tasks = @(Get-ValidationBuildTasks $plan -IncludeDeviceTestApk:$withTests)
    & (Join-Path $PSScriptRoot 'build.ps1') -Tasks $tasks
    Save-DeliveryReceipt $project $receipt $plan $before
}

if ($Phase -eq 'Validate') {
    Write-Output "Validation locale $Suite terminee ; aucun ADB. Utiliser -Phase Device -Suite $Suite pour livrer les APK valides."
    return
}

Assert-DeliveryReceipt $project $receipt $plan
# Re-resolve the physical serial just before install; IP/port may change during Gradle.
$connection = Resolve-AndroidDevice -AdbCommand $adb -HardwareSerial $config.hardwareSerial
if ($withTests) { Assert-AndroidUnlocked $adb $connection }
& (Join-Path $PSScriptRoot 'build-install.ps1') -DeviceSerial $connection -Suite $Suite -FullReason $FullReason -UseValidatedApk -Launch:(!$withTests)
if ($withTests) { & (Join-Path $PSScriptRoot 'test-vault-device.ps1') -Suite $Suite -FullReason $FullReason }
