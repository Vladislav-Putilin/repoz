param([switch]$SkipBuild)
$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    if (-not $SkipBuild) {
        & .\mvnw.cmd package
        if ($LASTEXITCODE -ne 0) { throw 'Maven build failed' }
    }
    # Учебный выпуск: исходники, тесты, документация и собранный JAR.
    Compress-Archive -LiteralPath src, docs, .mvn, pom.xml, mvnw, mvnw.cmd, run.cmd, `
        build-release.ps1, README.md, CHANGELOG.md, .gitignore, target\repoz2-1.1.jar `
        -DestinationPath target\graph-editor-1.1.zip -Force
    Write-Host 'Release: target/graph-editor-1.1.zip'
} finally {
    Pop-Location
}
