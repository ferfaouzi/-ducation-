#!/usr/bin/env bash
# Télécharge le moteur et le modèle de reconnaissance vocale (non versionnés dans git, ~190 Mo).
set -euo pipefail
cd "$(dirname "$0")/.."
B=https://github.com/k2-fsa/sherpa-onnx/releases/download
V=2.0.4; M=sherpa-onnx-streaming-zipformer-fr-2023-04-14; N=epoch-29-avg-9-with-averaged-model
mkdir -p app/libs app/src/main/assets/asr
[ -f app/libs/sherpa-onnx-$V.aar ] || curl -fL -o app/libs/sherpa-onnx-$V.aar $B/v$V/sherpa-onnx-$V.aar
if [ ! -f app/src/main/assets/asr/encoder.onnx ]; then
  T=$(mktemp -d); curl -fL $B/asr-models/$M.tar.bz2 | tar xj -C "$T"; A=app/src/main/assets/asr
  cp "$T/$M/encoder-$N.int8.onnx" $A/encoder.onnx; cp "$T/$M/decoder-$N.onnx" $A/decoder.onnx
  cp "$T/$M/joiner-$N.int8.onnx" $A/joiner.onnx; cp "$T/$M/tokens.txt" $A/tokens.txt; rm -r "$T"
fi
sha256sum -c tools/speech.sha256
