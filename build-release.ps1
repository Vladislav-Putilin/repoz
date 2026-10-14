param([switch]$SkipBuild)
$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    if (-not $SkipBuild) {
        & .\mvnw.cmd test package
        if ($LASTEXITCODE -ne 0) { throw 'Maven build failed' }
    }
    $releaseRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot 'target'))
    $releaseImage = [IO.Path]::GetFullPath((Join-Path $releaseRoot 'graph-editor-1.0'))
    $releaseZip = Join-Path $releaseRoot 'graph-editor-1.0-windows.zip'
    if (-not $releaseImage.StartsWith($releaseRoot + [IO.Path]::DirectorySeparatorChar)) {
        throw 'Invalid release path'
    }
    if (Test-Path -LiteralPath $releaseImage) {
        Remove-Item -LiteralPath $releaseImage -Recurse -Force
    }
    $jdkModules = Join-Path $env:JAVA_HOME 'jmods'
    if (Test-Path -LiteralPath (Join-Path $jdkModules 'javafx.controls.jmod')) {
        # Full JDK already contains matching JavaFX modules. Do not mix versions.
        $linker = Join-Path $env:JAVA_HOME 'bin\jlink.exe'
        $modulePath = $jdkModules + ';' + (Join-Path $releaseRoot 'repoz2-1.0.jar')
        & $linker --module-path $modulePath --add-modules com.example.repoz2 `
            --launcher GraphEditor=com.example.repoz2/com.example.repoz2.Launcher `
            --output $releaseImage --strip-debug --no-header-files --no-man-pages
        if ($LASTEXITCODE -ne 0) { throw 'jlink failed' }
        Copy-Item -LiteralPath README.md, CHANGELOG.md -Destination $releaseImage
        Copy-Item -LiteralPath docs -Destination $releaseImage -Recurse
        Compress-Archive -LiteralPath $releaseImage -DestinationPath $releaseZip -Force
    } else {
        & .\mvnw.cmd javafx:jlink
        if ($LASTEXITCODE -ne 0) { throw 'JavaFX jlink failed' }
    }
    $sourceZip = Join-Path $releaseRoot 'graph-editor-1.0-source.zip'
    Compress-Archive -LiteralPath src, docs, .mvn, pom.xml, mvnw, mvnw.cmd, run.cmd, `
        build-release.ps1, README.md, CHANGELOG.md, .gitignore -DestinationPath $sourceZip -Force
    Write-Host "Windows release: $releaseZip"
    Write-Host "Source release: $sourceZip"
} finally {
    Pop-Location
}
