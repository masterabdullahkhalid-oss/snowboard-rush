#!/usr/bin/env bash
# Builds and runs the headless Box2D physics probe (PhysProbe.java).
# Uses the jars from the gradle cache, so it does not need a display or the android SDK.
#
# Usage: ./run.sh            (run with the default JDK resolution)
#        JDK=/usr/lib/jvm/java-17-openjdk-amd64 ./run.sh
set -euo pipefail
cd "$(dirname "$0")"

# JDK: the box2d native loader needs a matching platform native, but any JDK with
# a working x86-64 libc works. This machine has java 17 / javac 21 mixed in PATH,
# so pick one JDK explicitly unless the caller overrides.
JDK="${JDK:-}"
if [ -z "$JDK" ]; then
    for c in /usr/lib/jvm/java-17-openjdk-amd64 /usr/lib/jvm/java-21-openjdk-amd64; do
        [ -x "$c/bin/javac" ] && JDK="$c" && break
    done
fi
[ -n "$JDK" ] || { echo "no JDK found, set JDK=/path/to/jdk"; exit 1; }

GDX_CACHE="$HOME/.gradle/caches"
find_jar() { # <artifact-dir> <glob>
    find "$GDX_CACHE" -path "*/$1/*" -name "$2" -not -name "*-sources.jar" -not -name "*-javadoc.jar" 2>/dev/null | head -1
}

CP="$(find_jar 'com.badlogicgames.gdx/gdx' 'gdx-[0-9]*.jar')"
CP="$CP:$(find_jar 'com.badlogicgames.gdx/gdx-box2d' 'gdx-box2d-[0-9]*.jar')"
CP="$CP:$(find_jar 'com.badlogicgames.gdx/gdx-platform' 'gdx-platform-*-natives-desktop.jar')"
CP="$CP:$(find_jar 'com.badlogicgames.gdx/gdx-box2d-platform' 'gdx-box2d-platform-*-natives-desktop.jar')"
CP="$CP:$(find_jar 'com.badlogicgames.gdx/gdx-jnigen-loader' 'gdx-jnigen-loader-*.jar')"

# every entry must exist (the jnigen-loader artifact name is a known trap)
IFS=':' read -ra PARTS <<< "$CP"
for p in "${PARTS[@]}"; do
    [ -n "$p" ] && [ -f "$p" ] || { echo "missing jar: '$p' — run a gradle build first so the cache is populated"; exit 1; }
done

"$JDK/bin/javac" -cp "$CP" PhysProbe.java
"$JDK/bin/java"  -cp "$CP:." PhysProbe
