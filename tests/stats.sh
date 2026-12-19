#!/bin/bash
set -eu
bash compile.sh src tests/StatsTest.kt -d out/stats-test.jar
java -cp 'out/stats-test.jar:../sdk/classes.jar:../sdk/compiler/json.jar:../sdk/deps/*:../sdk/android-35/android.jar' StatsTestKt
