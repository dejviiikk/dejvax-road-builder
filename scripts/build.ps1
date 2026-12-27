param([string[]]$GradleTasks = @('build'))
$ErrorActionPreference = 'Stop'
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    $javaCommand = (Get-Command java -ErrorAction Stop).Source
    & $javaCommand -classpath 'gradle/wrapper/gradle-wrapper.jar' org.gradle.wrapper.GradleWrapperMain @GradleTasks
    if ($LASTEXITCODE -ne 0) { throw "Gradle failed with exit code $LASTEXITCODE" }
    & python scripts/verify_assets.py
    if ($LASTEXITCODE -ne 0) { throw 'Asset verification failed' }
} finally {
    Pop-Location
}
