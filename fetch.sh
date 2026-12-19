#!/bin/bash
set -e
mkdir -p ../sdk/{compiler,deps}
cd ../sdk
get(){ [ -s "$2" ] || curl --retry 3 -fsSL "$1" -o "$2"; }
mvn(){ local g=${1//.//}; get "https://repo.maven.apache.org/maven2/$g/$2/$3/$2-$3.jar" "$4/$2.jar"; }
mvn org.jetbrains.kotlin kotlin-compiler-embeddable 2.1.21 compiler &
mvn org.jetbrains.kotlin kotlin-script-runtime 2.1.21 compiler &
mvn org.jetbrains.kotlin kotlin-reflect 1.6.10 compiler &
mvn org.jetbrains.intellij.deps trove4j 1.0.20200330 compiler &
mvn org.jetbrains annotations 24.1.0 compiler &
mvn org.jetbrains.kotlin kotlin-stdlib 2.1.21 deps &
mvn org.jetbrains.kotlinx kotlinx-coroutines-core-jvm 1.9.0 deps &
mvn org.jetbrains.kotlinx kotlinx-coroutines-android 1.9.0 deps &
mvn com.squareup.okhttp3 okhttp 4.12.0 deps &
mvn com.squareup.okio okio-jvm 3.6.0 deps &
mvn com.google.zxing core 3.5.3 deps &
mvn org.json json 20240303 compiler &
get https://dl.google.com/dl/android/maven2/com/android/tools/r8/8.10.21/r8-8.10.21.jar compiler/r8.jar &
if [ ! -d android-15 ];then get https://dl.google.com/android/repository/build-tools_r35_linux.zip tools.zip && unzip -qo tools.zip;fi &
if [ ! -d android-35 ];then get https://dl.google.com/android/repository/platform-35_r02.zip platform.zip && unzip -qo platform.zip;fi &
get https://repo.maven.apache.org/maven2/io/github/webrtc-sdk/android/144.7559.15/android-144.7559.15.aar rtc.aar && unzip -oq rtc.aar classes.jar 'jni/*' &
wait
