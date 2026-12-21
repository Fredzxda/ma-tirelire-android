function Get-MissingBuildJdkTools {
    param([Parameter(Mandatory)][string]$HomePath)
    foreach ($tool in @('java.exe', 'javac.exe', 'jlink.exe')) {
        if (-not (Test-Path -LiteralPath (Join-Path $HomePath "bin/$tool") -PathType Leaf)) {
            $tool
        }
    }
}

function Resolve-BuildJdk {
    param(
        [string]$FixedHome,
        [string[]]$StudioHomes,
        [string]$FallbackHome
    )

    if (-not [string]::IsNullOrWhiteSpace($FixedHome)) {
        if (-not [System.IO.Path]::IsPathRooted($FixedHome) -or $FixedHome -match '^[A-Za-z]:[^\\/]') {
            throw 'MA_TIRELIRE_JDK_HOME doit etre un chemin absolu vers un JDK.'
        }
        $missing = @(Get-MissingBuildJdkTools -HomePath $FixedHome)
        if ($missing.Count) {
            throw "JDK MA_TIRELIRE_JDK_HOME incomplet ($($missing -join ', ')). Corriger le chemin avant de relancer Gradle."
        }
        return (Resolve-Path -LiteralPath $FixedHome -ErrorAction Stop).ProviderPath
    }

    $homes = @($StudioHomes) + @($FallbackHome)
    foreach ($homePath in ($homes | Where-Object { -not [string]::IsNullOrWhiteSpace($_) } | Select-Object -Unique)) {
        if (-not [System.IO.Path]::IsPathRooted($homePath) -or $homePath -match '^[A-Za-z]:[^\\/]') { continue }
        if (-not @(Get-MissingBuildJdkTools -HomePath $homePath).Count) {
            return (Resolve-Path -LiteralPath $homePath -ErrorAction Stop).ProviderPath
        }
    }
    throw 'Aucun JDK complet (java.exe, javac.exe, jlink.exe). Installer le JDK Android Studio ou definir MA_TIRELIRE_JDK_HOME vers un JDK compatible.'
}
