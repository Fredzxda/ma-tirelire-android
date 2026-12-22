$ErrorActionPreference = 'Stop'
# Verify a fresh restricted child PowerShell, without changing user/system settings.
$exe = Join-Path $PSHOME $(if ($PSVersionTable.PSEdition -eq 'Desktop') { 'powershell.exe' } else { 'pwsh.exe' })
$bootstrap = [IO.Path]::Combine($PSScriptRoot, 'Initialize-HarnessModules.ps1')
$old = [Environment]::GetEnvironmentVariable('PSModulePath', 'Process')
try {
    $env:PSModulePath = [IO.Path]::Combine([IO.Path]::GetTempPath(), 'missing-modules-' + [guid]::NewGuid().ToString('N'))
    $foreign = $env:PSModulePath.Replace("'", "''")
    $command = "`$env:PSModulePath = '$foreign'; . '$bootstrap'; if (`$env:PSModulePath -ne '$foreign') { exit 5 }; if (-not (Get-Command Get-FileHash -ErrorAction Stop)) { exit 1 }; " +
        "if (-not (Test-Path -LiteralPath '$bootstrap')) { exit 2 }; " +
        "if (-not (Get-FileHash -LiteralPath '$bootstrap' -Algorithm SHA256).Hash) { exit 3 }; " +
        "if (-not (ConvertTo-Json @{ok=1} -Compress)) { exit 4 }; exit 0"
    & $exe -NoProfile -NonInteractive -Command $command
    if ($LASTEXITCODE -ne 0) { throw 'Modules natifs inaccessibles avec PSModulePath etranger.' }
    Write-Output 'Modules PowerShell natifs accessibles malgre PSModulePath etranger.'
}
finally { [Environment]::SetEnvironmentVariable('PSModulePath', $old, 'Process') }
exit 0
