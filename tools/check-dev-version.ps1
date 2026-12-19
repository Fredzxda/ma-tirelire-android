param([Parameter(Mandatory = $true)][string]$Version)
if ($Version.Trim() -cnotmatch '^\d+\.\d+\.\d+(?:-fix[1-9]\d*)?-dev$') {
    throw 'Version de developpement invalide : X.Y.Z-dev ou X.Y.Z-fixN-dev attendu.'
}
Write-Output 'Version de developpement valide.'
