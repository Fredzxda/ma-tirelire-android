$ErrorActionPreference = 'Stop'
. ([IO.Path]::Combine($PSScriptRoot, 'Initialize-HarnessModules.ps1'))
. (Join-Path $PSScriptRoot 'Get-ValidationPlan.ps1')
foreach ($name in @('play.ps1','build-install.ps1','test-vault-device.ps1','Get-ValidationPlan.ps1')) {
    $tokens = $null; $parseErrors = $null
    $null = [System.Management.Automation.Language.Parser]::ParseFile((Join-Path $PSScriptRoot $name), [ref]$tokens, [ref]$parseErrors)
    if ($parseErrors.Count) { throw ($parseErrors | Out-String) }
}
$count = 0
foreach ($suite in @('None','SettingsPages','Imports','ReminderClearing','Alerts','TemplateInput','Templates','ChequePayment','ValueDates','Chequebooks','Parties','Merchant','Usability','BankFields','NextDate','Icons','Forms','Operations','Exports','Visual087','AdvancedSearch','BatchActions','Reconciliation','ForecastBalances','Statistics','VisualRefresh','VisualFidelity','Suggestions','Storage')) {
    $plan = Get-ValidationPlan -Suite $suite
    if ($plan.AllUnitTests) { throw "$suite ne doit pas demander tous les tests unitaires." }
    if ($suite -eq 'None' -and ($plan.DeviceClasses -or $plan.UnitTests.Count)) { throw 'None doit etre vide.' }
    $preview = & (Join-Path $PSScriptRoot 'play.ps1') -Suite $suite -PlanOnly | ConvertFrom-Json
    if ($preview.DeviceClasses -ne $plan.DeviceClasses) { throw 'Play ne respecte pas le plan.' }
    $tasks = & (Join-Path $PSScriptRoot 'build-install.ps1') -DeviceSerial 'plan-only' -Suite $suite -PlanOnly | ConvertFrom-Json
    if ($suite -eq 'None' -and 'testDebugUnitTest' -in $tasks) { throw 'None lance des tests unitaires.' }
    if ($suite -ne 'None' -and @($tasks | Where-Object { $_ -eq '--tests' }).Count -ne $plan.UnitTests.Count) { throw 'Filtres unitaires absents.' }
    foreach ($deviceClass in ($plan.DeviceClasses -split ',' | Where-Object { $_ })) {
        $bits = $deviceClass -split '#'
        $file = Join-Path (Split-Path $PSScriptRoot -Parent) ('app/src/androidTest/java/' + $bits[0].Replace('.','/') + '.kt')
        if (-not (Test-Path -LiteralPath $file)) { throw "Classe absente : $deviceClass" }
        if ($bits.Count -gt 1 -and (Get-Content -LiteralPath $file -Raw -Encoding UTF8) -notmatch ([regex]::Escape('fun ' + $bits[1] + '('))) { throw "Methode absente : $deviceClass" }
    }
    $count++
}
$rejected = $false
try { & (Join-Path $PSScriptRoot 'play.ps1') -PlanOnly } catch { $rejected = $true }
if (-not $rejected) { throw 'Suite omise acceptee.' }
$rejected = $false
try { Get-ValidationPlan -Suite Full } catch { $rejected = $true }
if (-not $rejected) { throw 'Full sans justification accepte.' }
$full = Get-ValidationPlan -Suite Full -FullReason 'Verification du plan uniquement, aucun test execute'
if (-not $full.AllUnitTests) { throw 'Plan Full invalide.' }
Write-Output "$count plans cibles verifies, omission et Full sans justification refuses. Aucun ADB, build ou test telephone execute."

foreach ($version in @('0.8.1-dev', '0.8.0-fix1-dev')) {
    & (Join-Path $PSScriptRoot 'check-dev-version.ps1') -Version $version | Out-Null
}
foreach ($version in @('0.8.1', '0.8.1-dev-dev', '0.8.1-fix0-dev', '0.8.1-stable-dev')) {
    $rejected = $false
    try { & (Join-Path $PSScriptRoot 'check-dev-version.ps1') -Version $version | Out-Null } catch { $rejected = $true }
    if (-not $rejected) { throw "Version invalide acceptee : $version" }
}
$root = Split-Path $PSScriptRoot -Parent
$deviceTests = @(Get-ChildItem (Join-Path $root 'app/src/androidTest/java/org/matirelire/android') -Filter '*DeviceTest.kt' |
    ForEach-Object { 'org.matirelire.android.' + $_.BaseName })
if (Compare-Object @($full.DeviceClasses -split ',') $deviceTests) { throw 'Full ne couvre pas exactement les classes appareil.' }

. (Join-Path $PSScriptRoot 'DeliveryReceipt.ps1')
$tmp = Join-Path ([System.IO.Path]::GetTempPath()) ('matirelire-validation-' + [guid]::NewGuid().ToString('N'))
$null = New-Item -ItemType Directory -Path $tmp
try {
    & git -C $tmp init -q
    if ($LASTEXITCODE -ne 0) { throw 'Impossible de creer le depot de test.' }
    Set-Content -LiteralPath (Join-Path $tmp '.gitignore') -Value @('.gradle/', 'app/build/')
    $src = Join-Path $tmp 'source.txt'
    Set-Content -LiteralPath $src -Value 'source de test'
    & git -C $tmp add -- .gitignore source.txt
    & git -C $tmp -c user.name=Tests -c user.email=tests@example.invalid -c commit.gpgsign=false commit -qm 'Fixture'
    if ($LASTEXITCODE -ne 0) { throw 'Impossible de creer le commit de test.' }
    $apkDir = Join-Path $tmp 'app/build/outputs/apk/debug'
    $null = New-Item -ItemType Directory -Force -Path $apkDir
    $apk = Join-Path $apkDir 'app-debug.apk'
    Set-Content -LiteralPath $apk -Value 'APK fictif'
    Set-Content -LiteralPath (Join-Path $apkDir 'output-metadata.json') -Value '{}'
    $file = Join-Path $tmp '.gradle/validation.json'
    $plan = Get-ValidationPlan -Suite None
    $before = Get-DeliverySourceState $tmp
    Save-DeliveryReceipt $tmp $file $plan $before
    Assert-DeliveryReceipt $tmp $file $plan
    foreach ($changed in @($src, $apk)) {
        $old = Get-Content -LiteralPath $changed -Raw
        Add-Content -LiteralPath $changed -Value 'Modification'
        $rejected = $false
        try { Assert-DeliveryReceipt $tmp $file $plan } catch { $rejected = $true }
        if (-not $rejected) { throw 'Receipt valide malgre une modification.' }
        Set-Content -LiteralPath $changed -NoNewline -Value $old
        Assert-DeliveryReceipt $tmp $file $plan
    }
    $rejected = $false
    try { Assert-DeliveryReceipt $tmp $file (Get-ValidationPlan -Suite Alerts) } catch { $rejected = $true }
    if (-not $rejected) { throw 'Receipt accepte pour une autre suite.' }
}
finally { Remove-Item -LiteralPath $tmp -Recurse -Force }
Write-Output 'Versions, couverture Full et reprise sur APK valides verifiees sans appareil.'
