$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$buildDir = Join-Path $root "build"
$stubsSourceDir = Join-Path $root "compile-stubs\src\main\java"
$stubsClassesDir = Join-Path $buildDir "stubs"
$classesDir = Join-Path $buildDir "classes"
$outputJar = Join-Path $buildDir "EpicPlugin.jar"
$paperJar = Get-ChildItem -Path (Join-Path $root "lib") -Filter "paper-api-*.jar" | Sort-Object LastWriteTime -Descending | Select-Object -First 1
$stubSourcesFile = Join-Path $buildDir "stub-sources.txt"
$sourcesFile = Join-Path $buildDir "sources.txt"
$tempZip = Join-Path $buildDir "EpicPlugin.zip"

New-Item -ItemType Directory -Force -Path $stubsClassesDir | Out-Null
New-Item -ItemType Directory -Force -Path $classesDir | Out-Null

Remove-Item -Force -ErrorAction SilentlyContinue $outputJar
Remove-Item -Force -ErrorAction SilentlyContinue $tempZip
Remove-Item -Force -ErrorAction SilentlyContinue $stubSourcesFile
Remove-Item -Force -ErrorAction SilentlyContinue $sourcesFile

if (-not $paperJar) {
    throw "No paper-api jar found in lib."
}

$stubJavaFiles = Get-ChildItem -Path $stubsSourceDir -Recurse -Filter *.java -ErrorAction SilentlyContinue | ForEach-Object { $_.FullName }
if ($stubJavaFiles) {
    $stubJavaFiles | Set-Content -Path $stubSourcesFile -Encoding ASCII
    javac --release 21 -d $stubsClassesDir "@$stubSourcesFile"
    if ($LASTEXITCODE -ne 0) {
        throw "javac failed while compiling stubs."
    }
}

$javaFiles = Get-ChildItem -Path (Join-Path $root "src\main\java") -Recurse -Filter *.java | ForEach-Object { $_.FullName }
if (-not $javaFiles) {
    throw "No Java source files found."
}

$javaFiles | Set-Content -Path $sourcesFile -Encoding ASCII

javac --release 21 -cp "$stubsClassesDir;$paperJar.FullName" -d $classesDir "@$sourcesFile"
if ($LASTEXITCODE -ne 0) {
    throw "javac failed while compiling plugin sources."
}

Copy-Item -Path (Join-Path $root "src\main\resources\*") -Destination $classesDir -Recurse -Force

$stagingDir = Join-Path $buildDir "staging"
Remove-Item -Recurse -Force -ErrorAction SilentlyContinue $stagingDir
New-Item -ItemType Directory -Force -Path $stagingDir | Out-Null

Copy-Item -Path (Join-Path $classesDir "*") -Destination $stagingDir -Recurse -Force

Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
Remove-Item -Force -ErrorAction SilentlyContinue $tempZip
$zipFile = [System.IO.Compression.ZipFile]::Open($tempZip, [System.IO.Compression.ZipArchiveMode]::Create)
try {
    Get-ChildItem -Path $stagingDir -Recurse -File | ForEach-Object {
        $relativePath = $_.FullName.Substring($stagingDir.Length).TrimStart('\', '/').Replace('\', '/')
        [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zipFile, $_.FullName, $relativePath) | Out-Null
    }
}
finally {
    $zipFile.Dispose()
}

Move-Item -Force $tempZip $outputJar

Write-Host "Built $outputJar using $($paperJar.Name)"
