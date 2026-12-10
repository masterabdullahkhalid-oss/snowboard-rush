# Windows twin of run.sh: builds and runs the headless Box2D probe with the jars from the gradle cache.
# Exit code 0 = pass. Uses the JDK from $env:JDK, else javac/java on PATH.
Set-Location $PSScriptRoot
$cache = Join-Path $env:USERPROFILE '.gradle\caches\modules-2\files-2.1'
$cp = foreach ($want in @(
        @('com.badlogicgames.gdx\gdx', '^gdx-[0-9.]+\.jar$'),
        @('com.badlogicgames.gdx\gdx-box2d', '^gdx-box2d-[0-9.]+\.jar$'),
        @('com.badlogicgames.gdx\gdx-platform', 'natives-desktop\.jar$'),
        @('com.badlogicgames.gdx\gdx-box2d-platform', 'natives-desktop\.jar$'),
        @('com.badlogicgames.gdx\gdx-jnigen-loader', '^gdx-jnigen-loader-[0-9.]+\.jar$'))) {
    $jar = Get-ChildItem (Join-Path $cache $want[0]) -Recurse -File | Where-Object Name -match $want[1] |
        Sort-Object Name -Descending | Select-Object -First 1
    if (-not $jar) { Write-Error "missing jar for $($want[0]) - run a gradle build first"; exit 1 }
    $jar.FullName
}
$bin = if ($env:JDK) { "$env:JDK\bin\" } else { '' }
$out = Join-Path $env:TEMP 'lato-phys'
Remove-Item $out -Recurse -Force -ErrorAction SilentlyContinue
& "${bin}javac" -encoding UTF-8 -cp ($cp -join ';') -d $out PhysProbe.java
if ($LASTEXITCODE -ne 0) { exit 1 }
& "${bin}java" -cp (($cp -join ';') + ';' + $out) PhysProbe
exit $LASTEXITCODE
