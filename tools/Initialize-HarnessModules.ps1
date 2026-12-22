# Android Studio may launch another PowerShell with a foreign PSModulePath.
# Load the built-in modules from this PowerShell installation; no global setting change.
foreach ($moduleName in @('Microsoft.PowerShell.Management', 'Microsoft.PowerShell.Utility')) {
    $manifest = [IO.Path]::Combine($PSHOME, 'Modules', $moduleName, "$moduleName.psd1")
    if (-not [IO.File]::Exists($manifest)) {
        throw "Module PowerShell integre absent : $moduleName. Verifier l'installation PowerShell."
    }
    Import-Module -Name $manifest -Scope Local -ErrorAction Stop
}
