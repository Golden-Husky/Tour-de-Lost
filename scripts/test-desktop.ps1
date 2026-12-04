param([string] $Snapshots)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'java-tools.ps1')
& (Join-Path $PSScriptRoot 'build.ps1')

$root = Split-Path -Parent $PSScriptRoot
$classes = Get-TourBuildDirectory
$tools = Get-TourJavaTools
$tests = @(
    (Join-Path $root 'tests/tourdelost/ui/DesktopSmokeTest.java')
    (Join-Path $root 'tests/tourdelost/ui/GameplayLayoutTest.java')
)
& $tools.Javac -encoding UTF-8 --release 21 -cp $classes -d $classes @tests
if ($LASTEXITCODE -ne 0) { throw 'Desktop smoke test compilation failed.' }

$testArgs = @()
if ($Snapshots) {
    $testArgs += $Snapshots
}
& $tools.Java '-Djava.awt.headless=false' -cp $classes tourdelost.ui.DesktopSmokeTest @testArgs
if ($LASTEXITCODE -ne 0) { throw 'Desktop smoke test failed.' }
