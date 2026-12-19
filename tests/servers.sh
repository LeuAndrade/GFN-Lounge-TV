#!/bin/bash
set -eu
cd "$(dirname "$0")/.."
mkdir -p out
curl -fsSL --retry 2 https://prod.aby.geforcenow.nvidiagrid.net/v2/serverInfo -o out/abya.json
curl -fsSL --retry 2 https://prod.cloudmatchbeta.nvidiagrid.net/v2/serverInfo -o out/nvidia.json
bash compile.sh src/data tests/ServersTest.kt -d out/servers.jar
java -cp 'out/servers.jar:../sdk/compiler/json.jar:../sdk/deps/*:../sdk/android-35/android.jar' ServersTestKt out/abya.json out/nvidia.json
