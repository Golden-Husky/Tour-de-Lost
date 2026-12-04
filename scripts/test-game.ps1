param([string[]] $Level)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'java-tools.ps1')
& (Join-Path $PSScriptRoot 'build.ps1')

$root = Split-Path -Parent $PSScriptRoot
$classes = Get-TourBuildDirectory
$tools = Get-TourJavaTools
$test = Join-Path $root 'tests/tourdelost/ui/GameFlowTest.java'
& $tools.Javac -encoding UTF-8 --release 21 -cp $classes -d $classes $test
if ($LASTEXITCODE -ne 0) { throw 'Game flow test compilation failed.' }

& $tools.Java '-Djava.awt.headless=true' -cp $classes tourdelost.ui.GameFlowTest @Level
if ($LASTEXITCODE -ne 0) { throw 'Game flow test failed.' }
