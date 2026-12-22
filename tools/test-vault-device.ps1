param([string]$Suite, [switch]$PlanOnly, [string]$FullReason)
$ErrorActionPreference = 'Stop'
. ([IO.Path]::Combine($PSScriptRoot, 'Initialize-HarnessModules.ps1'))
. (Join-Path $PSScriptRoot 'Get-ValidationPlan.ps1')
$plan = Get-ValidationPlan -Suite $Suite -FullReason $FullReason
if ($PlanOnly) { $plan | ConvertTo-Json -Depth 3; return }
if (-not $plan.DeviceClasses) { throw 'Suite sans tests appareil. Utiliser Play -Suite None pour installer et lancer.' }
. (Join-Path $PSScriptRoot 'Resolve-AndroidDevice.ps1')
$project = Split-Path $PSScriptRoot -Parent
$configuration = Get-Content -LiteralPath (Join-Path $PSScriptRoot 'device.local.json') -Raw -Encoding UTF8 | ConvertFrom-Json
$adb = Join-Path $env:LOCALAPPDATA 'Android/Sdk/platform-tools/adb.exe'
$device = Resolve-AndroidDevice $adb $configuration.hardwareSerial
$apk = Join-Path $project 'app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk'
if (-not (Test-Path -LiteralPath $apk)) { throw 'Compiler assembleDebugAndroidTest avant ce controle.' }
& $adb -s $device install -r $apk
if ($LASTEXITCODE -ne 0) { throw 'Installation du test impossible.' }
Assert-AndroidUnlocked $adb $device
$classes = $plan.DeviceClasses
$result = @(& $adb -s $device shell am instrument -w -r -e class $classes org.matirelire.android.demo.test/androidx.test.runner.AndroidJUnitRunner)
$testExit = $LASTEXITCODE
$log = Join-Path $project '.gradle/ma-tirelire-device.log'
$result | Out-File -LiteralPath $log -Encoding utf8
if ($testExit -ne 0 -or -not ($result -match 'OK \([1-9][0-9]* tests?\)') -or ($result -match 'FAILURES!!!|INSTRUMENTATION_FAILED|Process crashed')) {
    throw "Tests appareil en echec. Journal local : $log"
}
$result | Select-String -Pattern '^OK \([1-9][0-9]* tests?\)$' | ForEach-Object { $_.Line }
$launch = @(& $adb -s $device shell am start -W -n org.matirelire.android.demo/org.matirelire.android.MainActivity)
if ($LASTEXITCODE -ne 0 -or -not ($launch -match '^Status:\s*ok\s*$')) { throw 'Lancement apres test non confirme.' }
Write-Output ('Suite ' + $Suite + ' reussie ; application relancee.')
