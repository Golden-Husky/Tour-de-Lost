Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'java-tools.ps1')
& (Join-Path $PSScriptRoot 'build.ps1')

$root = Split-Path -Parent $PSScriptRoot
$bin = Join-Path $root 'bin'
$tools = Get-TourJavaTools
$test = Join-Path $root 'tests/tourdelost/ui/WorldMapPreviewTest.java'
& $tools.Javac -encoding UTF-8 --release 21 -cp $bin -d $bin $test
if ($LASTEXITCODE -ne 0) { throw 'Preview test compilation failed.' }

foreach ($class in @(
    'tourdelost.world.WorldDemo'
    'tourdelost.world.DeliveryMapDemo'
    'tourdelost.world.WorldLevelMapsDemo'
    'tourdelost.ui.WorldMapPreviewTest'
)) {
    & $tools.Java '-Djava.awt.headless=true' -cp $bin $class
    if ($LASTEXITCODE -ne 0) { throw "$class failed." }
}
