# Builds Forge 1.20.1 and NeoForge 1.21.1, then merges them into one jar: dist/woodcraft-1.0.0.jar
param([string]$Jdk17 = "C:\Program Files\Eclipse Adoptium\jdk-17.0.13.11-hotspot",
      [string]$Jdk21 = "$env:USERPROFILE\.gradle\jdks\eclipse_adoptium-21-amd64-windows.2")
$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
foreach ($p in @(@('forge',$Jdk17), @('neoforge',$Jdk21))) {
    Push-Location (Join-Path $root $p[0])
    $env:JAVA_HOME = $p[1]
    & .\gradlew.bat build --no-daemon
    if ($LASTEXITCODE -ne 0) { throw "$($p[0]) build failed" }
    Pop-Location
}
Add-Type -AssemblyName System.IO.Compression, System.IO.Compression.FileSystem
$dist = Join-Path $root 'dist'; New-Item -ItemType Directory -Force $dist | Out-Null
$out = Join-Path $dist 'woodcraft-1.0.0.jar'; Remove-Item $out -ErrorAction SilentlyContinue
$seen = @{}
$zip = [System.IO.Compression.ZipFile]::Open($out, 'Create')
foreach ($src in @('forge\build\libs\woodcraft-forge-1.0.0.jar', 'neoforge\build\libs\woodcraft-neoforge-1.0.0.jar')) {
    $in = [System.IO.Compression.ZipFile]::OpenRead((Join-Path $root $src))
    foreach ($e in $in.Entries) {
        if ($e.FullName.EndsWith('/') -or $seen.ContainsKey($e.FullName)) { continue }
        $seen[$e.FullName] = 1
        $ne = $zip.CreateEntry($e.FullName)
        $s = $e.Open(); $d = $ne.Open(); $s.CopyTo($d); $d.Dispose(); $s.Dispose()
    }
    $in.Dispose()
}
$zip.Dispose()
Write-Host "Created $out"
