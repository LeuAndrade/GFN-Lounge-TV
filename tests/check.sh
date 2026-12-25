#!/bin/bash
set -eu
cd "$(dirname "$0")/.."
curl -fsSL https://static.nvidiagrid.net/supported-public-game-list/locales/gfnpc-pt-BR.json -o out/pt.json
bash compile.sh src/data src/stream/PadSlots.kt src/stream/InputEncoder.kt src/stream/Sdp.kt tests/Check.kt -d out/test.jar
java -cp 'out/test.jar:../sdk/compiler/json.jar:../sdk/deps/*:../sdk/android-35/android.jar' CheckKt out/pt.json
