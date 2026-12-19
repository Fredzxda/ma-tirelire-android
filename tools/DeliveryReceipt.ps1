function Get-DeliverySourceState($Project) {
    # Git object IDs represent content, not whether a file happens to be staged.
    $head = & git -C $Project rev-parse HEAD
    if ($LASTEXITCODE -ne 0) { throw 'Impossible de verifier HEAD.' }
    $entries = @(& git -C $Project -c core.quotePath=false ls-files --cached --others --exclude-standard)
    if ($LASTEXITCODE -ne 0) { throw 'Impossible de lister les fichiers du projet.' }
    $state = [ordered]@{ Head = "$head"; Files = [ordered]@{} }
    # Include build inputs that are deliberately ignored by Git, but never serialize contents.
    $inputs = @('local.properties','gradle/gradle-daemon-jvm.properties')
    foreach ($entry in (@($entries + $inputs) | Sort-Object -Unique -CaseSensitive)) {
        $path = Join-Path $Project $entry
        if (Test-Path -LiteralPath $path -PathType Leaf) {
            $state.Files[$entry] = (Get-FileHash -LiteralPath $path -Algorithm SHA256).Hash
        }
    }
    # The receipt (under .gradle) stores only a fingerprint of this snapshot.
    $json = ConvertTo-Json -InputObject $state -Compress -Depth 4
    $sha = [System.Security.Cryptography.SHA256]::Create()
    try { return [BitConverter]::ToString($sha.ComputeHash([Text.Encoding]::UTF8.GetBytes($json))) }
    finally { $sha.Dispose() }
}

function Get-DeliveryApkState($Project, $Plan) {
    $base = 'app/build/outputs/apk'
    $files = @("$base/debug/app-debug.apk","$base/debug/output-metadata.json")
    if ($Plan.DeviceClasses) { $files += "$base/androidTest/debug/app-debug-androidTest.apk" }
    return @($files | ForEach-Object { (Get-FileHash -LiteralPath (Join-Path $Project $_) -Algorithm SHA256).Hash })
}

function Save-DeliveryReceipt($Project, $Receipt, $Plan, $Before) {
    $after = Get-DeliverySourceState $Project
    if ($after -ne $Before) { throw 'Les sources ont change pendant Gradle. Revalider avant la livraison.' }
    $null = New-Item -ItemType Directory -Force -Path (Split-Path $Receipt -Parent)
    @{
        Plan = (ConvertTo-Json -InputObject $Plan -Depth 4 -Compress)
        Source = $after
        Apk = @(Get-DeliveryApkState $Project $Plan)
    } | ConvertTo-Json -Depth 4 | Set-Content -Encoding UTF8 -LiteralPath $Receipt
}

function Assert-DeliveryReceipt($Project, $Receipt, $Plan) {
    if (-not (Test-Path -LiteralPath $Receipt -PathType Leaf)) { throw 'Aucune validation locale. Lancer Play -Phase Validate avec la meme suite.' }
    $saved = Get-Content -LiteralPath $Receipt -Raw -Encoding UTF8 | ConvertFrom-Json
    if ($saved.Plan -ne (ConvertTo-Json -InputObject $Plan -Depth 4 -Compress) -or
        $saved.Source -ne (Get-DeliverySourceState $Project) -or
        ($saved.Apk -join ',') -ne ((Get-DeliveryApkState $Project $Plan) -join ',')) {
        throw 'Suite, sources ou APK changes depuis la validation. Relancer Play -Phase Validate.'
    }
}
