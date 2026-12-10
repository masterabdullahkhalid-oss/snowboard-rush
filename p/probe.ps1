# Unattended smoke + performance run of the desktop JAR (build it first: .\gradlew.bat :desktop:dist).
# Plays the game by itself for -Seconds, in a throw-away home folder so the real save is not touched.
# Exit code 0 = no exception, clean exit, and at least one finished run.
param(
    [int]$Seconds = 120,
    [switch]$Shots,        # save a screenshot every few seconds into %TEMP%\lato-probe\shots
    [string]$Taps,          # "seconds,x,y;..." fixed taps (screen fractions) instead of the periodic ones
    [string]$Seed,          # a preferences file to start from, to check how an old or damaged save loads
    [string]$Powers,        # e.g. "0,1,2,3,4,5,6,7": an orb of these kinds (meta/PowerUps) on every terrain section
    [string]$Treasures,     # e.g. "0,1,2,3": gem, letter, key, chest on every terrain section, in turn
    [string]$Event,         # 0..3: this mountain event (meta/Events) starts as the run does
    [string]$Look,          # "board,rider,trail" shown in this run, whatever the save says
    [double]$Every = 3,     # seconds between screenshots
    [switch]$NoGlCounters,  # fps without profiling overhead (draw calls then read 0)
    [string]$Java = $(if ($env:JDK) { "$env:JDK\bin\java.exe" } else { 'java' })
)
$jar = Join-Path $PSScriptRoot 'desktop\build\libs\desktop-1.0.jar'
$work = Join-Path $env:TEMP 'lato-probe'
Remove-Item $work -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force "$work\home" | Out-Null
if ($Seed) {
    New-Item -ItemType Directory -Force "$work\home\.prefs" | Out-Null
    Copy-Item -LiteralPath $Seed -Destination "$work\home\.prefs\lato"
}
$shotArgs = @(if ($Shots) { "-Dlato.probe.shots=`"$work\shots`"" })

if ($Powers) { $shotArgs += "-Dlato.probe.powers=$Powers" }

if ($Treasures) { $shotArgs += "-Dlato.probe.treasures=$Treasures" }

if ($Event) { $shotArgs += "-Dlato.probe.event=$Event" }

if ($Look) { $shotArgs += "-Dlato.probe.look=$Look" }

if ($Taps) { $shotArgs += "-Dlato.probe.taps=$Taps" }

if ($Every -ne 3) { $shotArgs += "-Dlato.probe.every=$Every" }

$p = Start-Process -FilePath $Java -PassThru -WorkingDirectory (Join-Path $PSScriptRoot 'assets') `
    -ArgumentList (@($shotArgs) + @("-Duser.home=`"$work\home`"", "-Dlato.probe=$Seconds", "-Dlato.probe.gl=$(-not $NoGlCounters)".ToLower().Replace('-dlato', '-Dlato'), '-jar', "`"$jar`"")) `
    -RedirectStandardOutput "$work\out.log" -RedirectStandardError "$work\err.log"
$null = $p.Handle  # needed so ExitCode is readable later
$timedOut = -not $p.WaitForExit(($Seconds + 60) * 1000)
if ($timedOut) { Stop-Process -Id $p.Id -Force }

$out = Get-Content "$work\out.log" -ErrorAction SilentlyContinue
$err = Get-Content "$work\err.log" -ErrorAction SilentlyContinue
$out | Where-Object { $_ -like 'PROBE*' }
$flags = @($out) + @($err) | Select-String '(Exception|Caused by|at ardash\.|NoClassDefFound)' | Select-Object -First 10
$save = Get-ChildItem "$work\home\.prefs" -Filter lato -ErrorAction SilentlyContinue
$ranOnce = $save -and (Select-String -Path $save.FullName -Pattern 'bestDistance' -Quiet)

"timedOut=$timedOut exit=$($p.ExitCode) finishedRun=$([bool]$ranOnce) exceptions=$(@($flags).Count)"
$flags
if ($ranOnce) { Get-Content $save.FullName | Select-String 'entry key' }
if ($timedOut -or $p.ExitCode -ne 0 -or $flags -or -not $ranOnce) { exit 1 }
exit 0
