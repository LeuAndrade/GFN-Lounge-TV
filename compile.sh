#!/bin/bash
set -eu
sdk=../sdk
mkdir -p out
cp=$(echo $sdk/deps/*.jar | tr ' ' :)
java -Xmx2200m -cp "$sdk/compiler/*:$sdk/deps/*" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -jvm-target 1.8 -cp "$sdk/android-35/android.jar:$sdk/classes.jar:$cp" "$@" 
