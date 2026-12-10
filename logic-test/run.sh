#!/bin/sh
# Compiles the pure game rules + probe with plain javac and runs it. Exit code 0 = pass.
# Uses the JDK from $JDK, else javac/java on PATH.
set -e
cd "$(dirname "$0")"
if [ -n "$JDK" ]; then JAVAC="$JDK/bin/javac"; JAVA="$JDK/bin/java"; else JAVAC=javac; JAVA=java; fi
rm -rf out
"$JAVAC" -encoding UTF-8 -d out ../p/core/src/ardash/lato/meta/Rules.java ../p/core/src/ardash/lato/meta/SaveStore.java ../p/core/src/ardash/lato/meta/SaveSchema.java ../p/core/src/ardash/lato/meta/Wallet.java ../p/core/src/ardash/lato/meta/PowerUps.java ../p/core/src/ardash/lato/meta/Treasures.java ../p/core/src/ardash/lato/meta/Garage.java ../p/core/src/ardash/lato/meta/Shop.java ../p/core/src/ardash/lato/meta/DailyGift.java ../p/core/src/ardash/lato/meta/RunGoal.java ../p/core/src/ardash/lato/meta/Weekly.java ../p/core/src/ardash/lato/meta/World.java ../p/core/src/ardash/lato/meta/Season.java ../p/core/src/ardash/lato/meta/Events.java ../p/core/src/ardash/lato/meta/Journey.java ../p/core/src/ardash/lato/meta/Revive.java LogicProbe.java
exec "$JAVA" -cp out LogicProbe
