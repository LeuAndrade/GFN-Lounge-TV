#!/bin/bash
set -eu
cd "$(dirname "$0")/.."
mkdir -p out
bash compile.sh src/data tests/ResumeTest.kt tests/TestLog.kt -d out/resume.jar
java -cp 'out/resume.jar:../sdk/compiler/json.jar:../sdk/deps/*:../sdk/android-35/android.jar' ResumeTestKt
