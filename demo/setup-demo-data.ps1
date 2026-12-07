<#
.SYNOPSIS
    Prepares this computer for the AstroPlan live demo (Windows).

.DESCRIPTION
    1. Copies the demo seed files in demo/seed/ into the folders AstroPlan reads at startup:
         demo/seed/astroplan/*.json          -> ~/.astroplan/
         demo/seed/satellite-tracker/*.json  -> ~/.satellite-tracker/
       An existing file is first renamed to <name>.bak-<timestamp>, so no data is lost.
       Run the script again at any time to reset the demo to the same starting state.
    2. Reports whether NASA_API_KEY and N2YO_API_KEY are available (values are never printed).
    3. Reports which Java version is on the PATH.

.PARAMETER HomeDir
    Folder that stands in for the user's home directory. Defaults to $HOME.
#>
param([string]$HomeDir = $HOME)

$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
$seedRoot = Join-Path $PSScriptRoot 'seed'
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$seedTargets = [ordered]@{ 'astroplan' = '.astroplan'; 'satellite-tracker' = '.satellite-tracker' }

Write-Host '== 1. Demo data =='
foreach ($seedName in $seedTargets.Keys) {
    $source = Join-Path $seedRoot $seedName
    if (-not (Test-Path $source)) { continue }
    $destination = Join-Path $HomeDir $seedTargets[$seedName]
    New-Item -ItemType Directory -Force -Path $destination | Out-Null
    foreach ($file in Get-ChildItem -Path $source -Filter '*.json' -File) {
        $target = Join-Path $destination $file.Name
        if (Test-Path $target) {
            $backup = "$target.bak-$stamp"
            Move-Item -Path $target -Destination $backup
            Write-Host "  backed up old $($file.Name) -> $backup"
        }
        Copy-Item -Path $file.FullName -Destination $target
        Write-Host "  installed $target"
    }
}

Write-Host '== 2. API keys =='
$envFile = Join-Path $repoRoot '.env'
foreach ($name in 'NASA_API_KEY', 'N2YO_API_KEY') {
    $inEnvironment = -not [string]::IsNullOrWhiteSpace([Environment]::GetEnvironmentVariable($name))
    $inDotEnv = (Test-Path $envFile) -and
        [bool](Select-String -Path $envFile -Pattern "^\s*$name\s*=\s*\S" -Quiet)
    if ($inEnvironment) {
        Write-Host "  $name : OK (environment variable)"
    } elseif ($inDotEnv) {
        Write-Host "  $name : OK (.env file)"
    } else {
        Write-Host "  $name : MISSING -> add it to $envFile (copy .env.example), or paste it into the in-app Connect panel" -ForegroundColor Yellow
    }
}

Write-Host '== 3. Java =='
if (Get-Command java -ErrorAction SilentlyContinue) {
    $version = cmd /c 'java -version 2>&1' | Select-Object -First 1
    Write-Host "  $version  (AstroPlan needs Java 11 or newer)"
} else {
    Write-Host '  java not found on PATH (fine if your IDE provides a JDK)' -ForegroundColor Yellow
}

Write-Host 'Done. Now launch app.AstroPlanApplication (see demo/README.md).'
