param([string[]] $Level)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'java-tools.ps1')
& (Join-Path $PSScriptRoot 'build.ps1')

$root = Split-Path -Parent $PSScriptRoot
$classes = Get-TourBuildDirectory
$tools = Get-TourJavaTools
$tests = @(
    (Join-Path $root 'tests/tourdelost/ui/GameFlowTest.java')
    (Join-Path $root 'tests/tourdelost/ui/LessonExpectations.java')
    (Join-Path $root 'tests/tourdelost/ui/GameplayLayoutTest.java')
    (Join-Path $root 'tests/tourdelost/ui/AudioSettingsTest.java')
    (Join-Path $root 'tests/tourdelost/ui/CountryMapArtTest.java')
)
& $tools.Javac -encoding UTF-8 --release 21 -cp $classes -d $classes @tests
if ($LASTEXITCODE -ne 0) { throw 'Game test compilation failed.' }

& $tools.Java '-Djava.awt.headless=true' -cp $classes tourdelost.ui.AudioSettingsTest
if ($LASTEXITCODE -ne 0) { throw 'Audio settings test failed.' }

& $tools.Java '-Djava.awt.headless=true' -cp $classes tourdelost.ui.GameFlowTest @Level
if ($LASTEXITCODE -ne 0) { throw 'Game flow test failed.' }

if (!$Level) {
    & $tools.Java '-Djava.awt.headless=true' -cp $classes tourdelost.ui.CountryMapArtTest
    if ($LASTEXITCODE -ne 0) { throw 'Country map artwork test failed.' }
    & $tools.Java '-Djava.awt.headless=true' -cp $classes tourdelost.ui.GameplayLayoutTest
    if ($LASTEXITCODE -ne 0) { throw 'Headless gameplay layout test failed.' }
}
