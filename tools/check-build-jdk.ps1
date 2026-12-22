$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'Resolve-BuildJdk.ps1')

function New-TestJdk {
    param([string]$Root, [string]$Name, [string[]]$Tools)
    $jdk = Join-Path $Root $Name
    $bin = Join-Path $jdk 'bin'
    $null = New-Item -ItemType Directory -Path $bin -Force
    foreach ($tool in $Tools) { $null = New-Item -ItemType File -Path (Join-Path $bin "$tool.exe") }
    return $jdk
}

$tmp = Join-Path ([IO.Path]::GetTempPath()) ('mati-jdk-test-' + [guid]::NewGuid().ToString('N'))
$oldJava = $env:JAVA_HOME
$oldFixed = $env:MA_TIRELIRE_JDK_HOME
$oldPath = $env:PATH
$oldExpected = $env:MA_TIRELIRE_EXPECTED_JDK_HOME
try {
    $incomplete = New-TestJdk $tmp 'VS Code Java' @('java', 'javac')
    $studio = New-TestJdk $tmp 'Android Studio JDK' @('java', 'javac', 'jlink')
    $alternate = New-TestJdk $tmp 'Other JDK' @('java', 'javac', 'jlink')
    if ((Resolve-BuildJdk -StudioHomes $studio -FallbackHome $alternate) -ne $studio) {
        throw 'Android Studio doit passer avant JAVA_HOME.'
    }
    if ((Resolve-BuildJdk -StudioHomes $incomplete -FallbackHome $alternate) -ne $alternate) {
        throw 'Un JDK sans jlink ne doit pas etre retenu.'
    }
    if ((Resolve-BuildJdk -FixedHome $alternate -StudioHomes $studio) -ne $alternate) {
        throw 'La configuration explicite doit rester prioritaire.'
    }
    $rejected = $false
    try { Resolve-BuildJdk -FixedHome $incomplete -StudioHomes $studio }
    catch { $rejected = $_.Exception.Message -like '*jlink.exe*' }
    if (-not $rejected) { throw 'Un choix explicite invalide doit echouer, sans repli silencieux.' }

    # Exercise build.ps1 through its usual entry point with a fake wrapper.
    $scripts = Join-Path $tmp 'tools'
    $null = New-Item -ItemType Directory -Path $scripts
    Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'build.ps1'), (Join-Path $PSScriptRoot 'Resolve-BuildJdk.ps1'), (Join-Path $PSScriptRoot 'Initialize-HarnessModules.ps1'), (Join-Path $PSScriptRoot 'check-daemon-jdk.init.gradle') -Destination $scripts
    $wrapper = Join-Path $tmp 'gradlew.bat'
    if ($env:OS -eq 'Windows_NT') {
        Set-Content -LiteralPath $wrapper -Encoding Ascii -Value @(
            '@echo off',
            'echo java-home=[%JAVA_HOME%]',
            'echo expected-home=[%MA_TIRELIRE_EXPECTED_JDK_HOME%]',
            'echo arg1=[%~1]',
            'echo arg2=[%~2]',
            'echo arg3=[%~3]',
            'echo arg4=[%~4]',
            'echo arg5=[%~5]',
            'echo arg6=[%~6]',
            'exit /b %MATI_FAKE_EXIT%'
        )
    } else {
        Set-Content -LiteralPath $wrapper -Encoding Ascii -Value @(
            '#!/bin/sh',
            'printf "java-home=[%s]\nexpected-home=[%s]\narg1=[%s]\narg2=[%s]\narg3=[%s]\narg4=[%s]\narg5=[%s]\narg6=[%s]\n" "$JAVA_HOME" "$MA_TIRELIRE_EXPECTED_JDK_HOME" "$1" "$2" "$3" "$4" "$5" "$6"',
            'exit "$MATI_FAKE_EXIT"'
        )
        & chmod +x $wrapper
        if ($LASTEXITCODE -ne 0) { throw 'Impossible de preparer le wrapper simule.' }
    }
    $env:JAVA_HOME = $incomplete
    $entry = Join-Path $scripts 'build.ps1'
    $log = Join-Path $tmp '.gradle/ma-tirelire-build.log'
    $env:MA_TIRELIRE_JDK_HOME = $incomplete
    $rejected = $false
    try { & $entry -Tasks 'assembleDebug' } catch { $rejected = $_.Exception.Message -like '*jlink.exe*' }
    if (-not $rejected -or (Test-Path -LiteralPath $log)) { throw 'Gradle lance malgre un JDK invalide.' }

    $env:MA_TIRELIRE_JDK_HOME = $studio
    $oldExit = $env:MATI_FAKE_EXIT
    try {
        $env:MATI_FAKE_EXIT = '0'
        & $entry -Tasks 'assembleDebug' | Out-Null
        $lines = Get-Content -LiteralPath $log
        foreach ($expected in @("java-home=[$studio]", "expected-home=[$studio]", "arg1=[-Dorg.gradle.java.home=$studio]", 'arg2=[--console]', 'arg3=[plain]', 'arg4=[--init-script]', "arg5=[$(Join-Path $scripts 'check-daemon-jdk.init.gradle')]", 'arg6=[assembleDebug]')) {
            if ($expected -notin $lines) { throw "Parametre du wrapper absent : $expected" }
        }
        $env:MATI_FAKE_EXIT = '7'
        $failed = $false
        try { & $entry -Tasks 'assembleDebug' | Out-Null }
        catch { $failed = $_.Exception.Message -like 'Gradle a echoue (7,*' }
        if (-not $failed) { throw 'Code de sortie du wrapper perdu.' }
        if ($env:JAVA_HOME -ne $incomplete -or $env:PATH -ne $oldPath -or $env:MA_TIRELIRE_EXPECTED_JDK_HOME -ne $oldExpected) { throw 'Environnement du terminal modifie.' }
    }
    finally { [Environment]::SetEnvironmentVariable('MATI_FAKE_EXIT', $oldExit, 'Process') }
    Write-Output 'JDK complet, priorites, arguments de Gradle et erreurs verifies sans SDK ni appareil.'
}
finally {
    [Environment]::SetEnvironmentVariable('JAVA_HOME', $oldJava, 'Process')
    [Environment]::SetEnvironmentVariable('MA_TIRELIRE_JDK_HOME', $oldFixed, 'Process')
    if (Test-Path -LiteralPath $tmp) {
        $resolved = (Resolve-Path -LiteralPath $tmp).ProviderPath
        $tempRoot = (Resolve-Path -LiteralPath ([IO.Path]::GetTempPath())).ProviderPath.TrimEnd([IO.Path]::DirectorySeparatorChar)
        if ((Split-Path -Parent $resolved) -eq $tempRoot -and (Split-Path -Leaf $resolved) -match '^mati-jdk-test-[0-9a-f]{32}$') {
            Remove-Item -LiteralPath $resolved -Recurse -Force
        }
    }
}

# The deliberate native failure was asserted above. Do not let Actions relay
# its stale LASTEXITCODE. A failed assertion still stops before this line.
exit 0
