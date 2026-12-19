param([string[]]$Tasks)
$ErrorActionPreference = 'Stop'
if (-not $Tasks) { throw 'Preciser -Tasks, ou utiliser play.ps1 -Phase Validate -Suite <lot>.' }

. (Join-Path $PSScriptRoot 'Resolve-BuildJdk.ps1')
$studioHomes = @($env:ProgramW6432, $env:ProgramFiles) |
    Where-Object { $_ } | ForEach-Object { Join-Path $_ 'Android/Android Studio/jbr' }
$jdk = Resolve-BuildJdk -FixedHome $env:MA_TIRELIRE_JDK_HOME -StudioHomes $studioHomes -FallbackHome $env:JAVA_HOME
$oldJavaHome = [Environment]::GetEnvironmentVariable('JAVA_HOME', 'Process')
$oldPath = [Environment]::GetEnvironmentVariable('PATH', 'Process')
$timer = [Diagnostics.Stopwatch]::StartNew()
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    $logDir = Join-Path (Get-Location) '.gradle'
    $null = New-Item -ItemType Directory -Force -Path $logDir
    $logPath = Join-Path $logDir 'ma-tirelire-build.log'
    $env:JAVA_HOME = $jdk
    $env:PATH = (Join-Path $jdk 'bin') + [IO.Path]::PathSeparator + $oldPath
    # JAVA_HOME selects the wrapper JVM. Set the build JVM as well, overriding
    # org.gradle.java.home in user Gradle properties (e.g. VS Code's Java).
    $gradleJava = "-Dorg.gradle.java.home=$jdk"
    Write-Output "JDK valide (java, javac, jlink) : $jdk"
    # Windows PowerShell can turn native stderr into errors; inspect exit code explicitly.
    $ErrorActionPreference = 'Continue'
    # Pass the flag and value separately through the Windows batch wrapper.
    & .\gradlew.bat $gradleJava --console plain @Tasks 2>&1 |
        Out-File -LiteralPath $logPath -Encoding utf8 -ErrorAction Stop
    $code = $LASTEXITCODE
    $seconds = [int]$timer.Elapsed.TotalSeconds
    if ($code -ne 0) { throw "Gradle a echoue ($code, ${seconds}s). Journal local : $logPath" }
    Write-Output "Gradle OK (${seconds}s). Journal local : $logPath"
}
finally {
    [Environment]::SetEnvironmentVariable('JAVA_HOME', $oldJavaHome, 'Process')
    [Environment]::SetEnvironmentVariable('PATH', $oldPath, 'Process')
    Pop-Location
}
