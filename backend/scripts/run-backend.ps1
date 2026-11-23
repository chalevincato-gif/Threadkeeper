param([switch]$MigrateOnly)

$ErrorActionPreference = 'Stop'
Set-Location (Split-Path $PSScriptRoot -Parent)
if (-not $env:JAVA_HOME -or -not (Test-Path (Join-Path $env:JAVA_HOME 'bin/java.exe'))) {
  throw 'Set JAVA_HOME to JDK 17 or newer (the project IDE uses Corretto 22; the default Windows Java may be Java 8).'
}
$javaVersion = Get-Content (Join-Path $env:JAVA_HOME 'release')
$javaMajor = $javaVersion | Select-String '^JAVA_VERSION="(\d+)' | ForEach-Object { [int]$_.Matches[0].Groups[1].Value }
if (-not (Test-Path (Join-Path $env:JAVA_HOME 'bin/javac.exe')) -or -not $javaMajor -or $javaMajor -lt 17) { throw 'Threadkeeper requires JDK 17 or newer. Set JAVA_HOME to a supported JDK.' }
# Reuse project-local caches when available; normal sbt caches are used otherwise.
$projectRoot = Split-Path (Get-Location).Path -Parent
if (Test-Path (Join-Path $projectRoot 'tools/sbt-boot')) {
  if (-not $env:COURSIER_CACHE) { $env:COURSIER_CACHE = Join-Path $projectRoot 'tools/coursier-cache' }
  if (-not $env:SBT_OPTS) {
    $env:SBT_OPTS = "-Dsbt.boot.directory=$projectRoot/tools/sbt-boot -Dsbt.global.base=$projectRoot/tools/sbt-global -Dsbt.ivy.home=$projectRoot/tools/ivy2 -Dsbt.coursier.home=$projectRoot/tools/coursier-cache -Dsbt.server.autostart=false"
  }
}
if (Test-Path '.env') {
  foreach ($line in Get-Content '.env') {
    if ($line -match '^([A-Z_]+)=(.*)$') {
      Set-Item -Path "Env:$($matches[1])" -Value $matches[2]
    }
  }
}
$task = 'run'
if ($MigrateOnly) {
  $env:APPLICATION_SCHEMA_ACTION = 'upgrade'
  $task = 'runMain services.system.ApplyApplicationMigrations'
}
$sbtCommand = Get-Command sbt -ErrorAction SilentlyContinue
if ($sbtCommand) { & $sbtCommand.Source $task }
else {
  $bundledSbt = Join-Path $PSScriptRoot '../../tools/sbt-1.10.11/bin/sbt.bat'
  if (Test-Path $bundledSbt) { & $bundledSbt $task }
  else { throw 'Install sbt 1.10.11 and add it to PATH. Configure JAVA_HOME with JDK 17 or newer.' }
}
exit $LASTEXITCODE
