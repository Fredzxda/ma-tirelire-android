param([string[]]$Tasks)
$ErrorActionPreference = 'Stop'
if (-not $Tasks) { throw 'Preciser -Tasks, ou utiliser play.ps1 -Phase Validate -Suite <lot>.' }
$studioJava = 'C:\Program Files\Android\Android Studio\jbr'
if (-not (Test-Path -LiteralPath "$studioJava/bin/java.exe")) { throw 'Configurer le chemin du JDK Android Studio dans tools/build.ps1.' }
$env:JAVA_HOME = $studioJava
$env:PATH = "$studioJava/bin;$env:PATH"
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    $logDir = Join-Path (Get-Location) '.gradle'
    $null = New-Item -ItemType Directory -Force -Path $logDir
    $logPath = Join-Path $logDir 'ma-tirelire-build.log'
    # Windows PowerShell can turn native stderr into errors; inspect exit code explicitly.
    $ErrorActionPreference = 'Continue'
    & .\gradlew.bat @Tasks 2>&1 | Out-File -LiteralPath $logPath -Encoding utf8 -ErrorAction Stop
    $code = $LASTEXITCODE
    if ($code -ne 0) { throw "Gradle a echoue ($code). Journal local : $logPath" }
    Write-Output "Gradle OK. Journal local : $logPath"
}
finally { Pop-Location }
