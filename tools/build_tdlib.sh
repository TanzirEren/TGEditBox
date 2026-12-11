#!/usr/bin/env bash
# Builds official TDLib (Java/JNI) for Android using Telegram's own scripts.
set -euo pipefail
ROOT="$(pwd)"; OUT="$ROOT/tdlib-out"
rm -rf td tdlib-out
git clone --depth 1 https://github.com/tdlib/td.git td
cd td/example/android
./fetch-sdk.sh
./build-openssl.sh
./build-tdlib.sh
cd "$ROOT"
mkdir -p "$OUT/java" "$OUT/jniLibs"
TDAPI=$(find td -name TdApi.java | head -1)
CLIENT=$(find td -name Client.java -path '*org/drinkless/tdlib*' | head -1)
[ -n "$TDAPI" ] && [ -n "$CLIENT" ] || { echo "TdApi.java / Client.java not found"; exit 1; }
cp "$TDAPI" "$CLIENT" "$OUT/java/"
for abi in arm64-v8a armeabi-v7a; do
  so=$(find td/example/android -path "*/$abi/libtdjni.so" | head -1)
  [ -n "$so" ] || { echo "libtdjni.so missing for $abi"; exit 1; }
  mkdir -p "$OUT/jniLibs/$abi"; cp "$so" "$OUT/jniLibs/$abi/"
done
echo "TDLib ready in $OUT"
