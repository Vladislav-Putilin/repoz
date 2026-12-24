param([switch]$Run, [switch]$Test)
$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    $jdk = $null
    $candidates = @()
    if ($env:JAVA_HOME) { $candidates += $env:JAVA_HOME }
    $candidates += 'C:\Program Files\BellSoft\LibericaJDK-25-Full'
    $compiler = Get-Command javac -ErrorAction SilentlyContinue
    if ($compiler) { $candidates += Split-Path (Split-Path $compiler.Source) }
    foreach ($candidate in $candidates) {
        $java = Join-Path $candidate 'bin/java.exe'
        $javac = Join-Path $candidate 'bin/javac.exe'
        if ((Test-Path $java) -and (Test-Path $javac)) {
            $modules = & $java --list-modules
            if ($modules -match '^javafx.media@' -and $modules -match '^javafx.controls@') { $jdk = $candidate; break }
        }
    }
    if (-not $jdk) { throw 'Use a Full JDK with JavaFX (for example Liberica JDK 25 Full), and set JAVA_HOME.' }
    $java = Join-Path $jdk 'bin/java.exe'
    $javac = Join-Path $jdk 'bin/javac.exe'
    $jar = Join-Path $jdk 'bin/jar.exe'
    New-Item -ItemType Directory -Force 'build/classes' | Out-Null
    $sources = @(Get-ChildItem 'src/main/java' -Filter '*.java' -Recurse | ForEach-Object { $_.FullName })
    & $javac -encoding UTF-8 -d build/classes @sources
    if ($LASTEXITCODE -ne 0) { throw 'Compilation failed.' }
    Copy-Item 'src/main/resources/*' 'build/classes' -Recurse -Force
    & $jar --create --file build/Observer.jar --main-class observer.Main -C build/classes .
    if ($LASTEXITCODE -ne 0) { throw 'JAR creation failed.' }
    Write-Host 'Build successful: build/Observer.jar'
    if ($Test) {
        New-Item -ItemType Directory -Force 'build/test-classes' | Out-Null
        $testSources = @(Get-ChildItem 'src/test/java' -Filter '*.java' -Recurse | ForEach-Object { $_.FullName })
        & $javac -encoding UTF-8 --module-path build/Observer.jar --patch-module observer=src/test/java -d build/test-classes @testSources
        if ($LASTEXITCODE -ne 0) { throw 'Test compilation failed.' }
        & $java --module-path build/Observer.jar --patch-module observer=build/test-classes --module observer/observer.TimeServerTest
        if ($LASTEXITCODE -ne 0) { throw 'Model tests failed.' }
        & $java --enable-native-access=javafx.graphics,javafx.media --module-path build/Observer.jar --module observer/observer.Main --smoke-test
        if ($LASTEXITCODE -ne 0) { throw 'GUI smoke test failed.' }
    }
    if ($Run) {
        & $java --enable-native-access=javafx.graphics,javafx.media --module-path build/Observer.jar --module observer/observer.Main
        if ($LASTEXITCODE -ne 0) { throw 'Application failed.' }
    }
} finally { Pop-Location }
