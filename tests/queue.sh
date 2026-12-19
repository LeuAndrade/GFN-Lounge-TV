#!/bin/bash
set -eu
cd "$(dirname "$0")/.."
mkdir -p out
bash compile.sh src/data tests/QueueTest.kt -d out/queue.jar
java -cp 'out/queue.jar:../sdk/compiler/json.jar:../sdk/deps/*:../sdk/android-35/android.jar' QueueTestKt
