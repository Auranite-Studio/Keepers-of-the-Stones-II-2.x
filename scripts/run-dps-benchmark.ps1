param(
    [string]$JavaPath = "",
    [switch]$SkipGradle,
    [switch]$NoPng
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

function Get-JavaMajor {
    param([string]$JavaExe)
    try {
        $output = (& cmd.exe /c "`"$JavaExe`" -version 2>&1" | Out-String)
        if ($output -match 'version "(\d+)') {
            return [int]$Matches[1]
        }
    } catch {
        return 0
    }
    return 0
}

function Find-Java21 {
    param([string]$Preferred)
    $candidates = New-Object System.Collections.Generic.List[string]
    if ($Preferred) { $candidates.Add($Preferred) }
    if ($env:JAVA_HOME) { $candidates.Add((Join-Path $env:JAVA_HOME "bin\java.exe")) }
    $javaCommand = Get-Command java.exe -ErrorAction SilentlyContinue
    if ($javaCommand) { $candidates.Add($javaCommand.Source) }
    $patterns = @(
        "C:\Program Files\Java\jdk-21*\bin\java.exe",
        "C:\Program Files\Eclipse Adoptium\jdk-21*\bin\java.exe",
        "C:\Program Files\Microsoft\jdk-21*\bin\java.exe",
        "C:\Program Files\Zulu\zulu-21\bin\java.exe",
        "C:\Program Files\Amazon Corretto\jdk21*\bin\java.exe"
    )
    foreach ($pattern in $patterns) {
        Get-ChildItem -Path $pattern -ErrorAction SilentlyContinue | ForEach-Object {
            $candidates.Add($_.FullName)
        }
    }
    foreach ($candidate in ($candidates | Select-Object -Unique)) {
        if ($candidate -and (Test-Path $candidate) -and ((Get-JavaMajor $candidate) -eq 21)) {
            return $candidate
        }
    }
    throw "JDK 21 was not found. Pass -JavaPath <path-to-java.exe> or install JDK 21."
}

$java = Find-Java21 -Preferred $JavaPath
Write-Host "Java 21: $java"

$csvSource = Join-Path $root "build\gameTestRun\kots-dps-results.csv"
$gameTestLog = Join-Path $root "build\gameTestRun\logs\latest.log"
$csvDest = Join-Path $root "docs\dps-benchmark.csv"
$svgDest = Join-Path $root "docs\dps-benchmark.svg"
$pngDest = Join-Path $root "docs\dps-benchmark.png"

$testsFailed = $false
$testFailureMessage = ""

if (-not $SkipGradle) {
    Write-Host "Running Gradle: build runGameTestServer ..."
    Remove-Item $csvSource -Force -ErrorAction SilentlyContinue
    Remove-Item $gameTestLog -Force -ErrorAction SilentlyContinue
    & $java -cp (Join-Path $root "gradle\wrapper\gradle-wrapper.jar") org.gradle.wrapper.GradleWrapperMain build runGameTestServer
    $gradleExit = $LASTEXITCODE

    if ($gradleExit -ne 0) {
        $testsFailed = $true
        $testFailureMessage = "Gradle exited with code $gradleExit."
    }
    if (Test-Path $gameTestLog) {
        $logTail = Get-Content -Path $gameTestLog -Tail 300
        if (($logTail -match 'required tests failed') -or -not ($logTail -match 'All \d+ required tests passed')) {
            $testsFailed = $true
            $failedLines = $logTail | Where-Object { $_ -match 'failed at |required tests failed' }
            if ($failedLines) {
                $testFailureMessage = ($failedLines | Select-Object -Last 10) -join [Environment]::NewLine
            } elseif (-not $testFailureMessage) {
                $testFailureMessage = "GameTest run did not report that all required tests passed."
            }
        }
    } elseif (-not $testFailureMessage) {
        $testsFailed = $true
        $testFailureMessage = "GameTest log was not created: $gameTestLog"
    }
} else {
    Write-Host "Skipping Gradle (-SkipGradle): using existing GameTest CSV."
}

if (-not (Test-Path $csvSource)) {
    throw "DPS CSV was not found: $csvSource. Run the GameTest benchmark first."
}

Copy-Item $csvSource $csvDest -Force
$rows = Import-Csv $csvDest
if (-not $rows -or $rows.Count -lt 2) {
    throw "DPS CSV has no data rows: $csvDest"
}
$implemented = @($rows | Where-Object { $_.implemented -eq "true" })
if ($implemented.Count -eq 0) {
    throw "DPS CSV has no implemented stones: $csvDest"
}

$nodeCommand = Get-Command node.exe -ErrorAction SilentlyContinue
if (-not $nodeCommand) {
    throw "Node.js was not found in PATH. It is required to generate the SVG chart."
}
Write-Host "Generating SVG chart ..."
& $nodeCommand.Source (Join-Path $root "scripts\generate-dps-chart.mjs") $csvDest $svgDest
if ($LASTEXITCODE -ne 0) {
    throw "SVG chart generation failed with exit code $LASTEXITCODE."
}

if (-not $NoPng) {
    $browserCandidates = New-Object System.Collections.Generic.List[string]
    if (${env:ProgramFiles(x86)}) {
        $browserCandidates.Add((Join-Path ${env:ProgramFiles(x86)} "Microsoft\Edge\Application\msedge.exe"))
        $browserCandidates.Add((Join-Path ${env:ProgramFiles(x86)} "Google\Chrome\Application\chrome.exe"))
    }
    if ($env:ProgramFiles) {
        $browserCandidates.Add((Join-Path $env:ProgramFiles "Microsoft\Edge\Application\msedge.exe"))
        $browserCandidates.Add((Join-Path $env:ProgramFiles "Google\Chrome\Application\chrome.exe"))
    }
    $browsers = $browserCandidates | Where-Object { $_ -and (Test-Path $_) } | Select-Object -Unique
    if ($browsers) {
        Remove-Item $pngDest -Force -ErrorAction SilentlyContinue
        $height = 230 + $rows.Count * 25
        $svgUri = ([System.Uri]$svgDest).AbsoluteUri
        $previousPreference = $ErrorActionPreference
        $ErrorActionPreference = "SilentlyContinue"
        try {
            foreach ($browser in $browsers) {
                $profileDir = Join-Path $env:TEMP ("kots-dps-benchmark-" + [guid]::NewGuid().ToString("N"))
                Write-Host "Generating PNG chart ..."
                & $browser --headless=new --disable-gpu --hide-scrollbars --no-first-run `
                    "--user-data-dir=$profileDir" "--window-size=1240,$height" `
                    "--screenshot=$pngDest" $svgUri 2>$null | Out-Null
                $deadline = (Get-Date).AddSeconds(15)
                while ((Get-Date) -lt $deadline) {
                    if ((Test-Path $pngDest) -and ((Get-Item $pngDest).Length -gt 0)) { break }
                    Start-Sleep -Milliseconds 100
                }
                Remove-Item $profileDir -Recurse -Force -ErrorAction SilentlyContinue
                if ((Test-Path $pngDest) -and ((Get-Item $pngDest).Length -gt 0)) { break }
            }
        } finally {
            $ErrorActionPreference = $previousPreference
        }
        if ((Test-Path $pngDest) -and ((Get-Item $pngDest).Length -gt 0)) {
            Write-Host "PNG: $pngDest"
        } else {
            Write-Warning "PNG was not generated (Edge/Chrome headless failed). SVG and CSV are ready."
        }
    } else {
        Write-Warning "Edge/Chrome was not found. Skipping PNG generation."
    }
}

Write-Host ""
Write-Host "DPS benchmark results (60 s, neutral cow):"
$table = $implemented | ForEach-Object {
    [PSCustomObject]@{
        Element = $_.element
        Total = [math]::Round([double]$_.total_damage, 4)
        DPS = [math]::Round([double]$_.dps, 4)
        AttacksDamage = if ($null -ne $_.ordinary_attack_damage) { [double]$_.ordinary_attack_damage } else { [math]::Round(([double]$_.normal_weapon_damage + [double]$_.crit_damage - [double]$_.ability_crit_damage), 4) }
        Ability = if ($null -ne $_.direct_ability_damage) { [double]$_.direct_ability_damage } else { [math]::Round(([double]$_.normal_ability_damage + [double]$_.ability_crit_damage), 4) }
        Resonance = [math]::Round([double]$_.resonance_damage, 4)
        Other = [math]::Round([double]$_.other_damage, 4)
        Attacks = [int]$_.attacks
        Crits = [int]$_.crit_hits
        ResonanceExplosions = [int]$_.resonance_explosions
    }
}
$table | Format-Table -AutoSize

Write-Host "Updated:"
Write-Host "  $csvDest"
Write-Host "  $svgDest"
if (-not $NoPng) { Write-Host "  $pngDest" }

if ($testsFailed) {
    Write-Warning "Reports were updated from the fresh CSV, but GameTest reported failures:"
    if ($testFailureMessage) { Write-Host $testFailureMessage }
    exit 1
}
