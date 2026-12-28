#!/usr/bin/env bash
set -eu
dest="${1:?Provide model cache path}"
mkdir -p "$dest"
cd "$dest"
fetch(){
 if ! test -s "$2"; then curl --fail --location --retry 3 "$1" -o "$2"; fi
 echo "$3  $2" | sha256sum -c -
}
for a in lite lite-api; do
 hash=815ef39f7d40f579adda1c7bcb7ce090685fb286777ffd8283f33202f67da1b4
 if [[ $a == lite-api ]]; then hash=ce5f6cc1924f0b9eb0fc339e0d3a3e6c9d041b9deb5e99f800fd6a42150f1875; fi
 fetch "https://dl.google.com/dl/android/maven2/com/google/ai/edge/litert/${a/lite/litert}/1.4.1/${a/lite/litert}-1.4.1.aar" "$a.aar" "$hash"
 unzip -oq "$a.aar" -d "$a"
done
fetch https://storage.googleapis.com/mediapipe-models/image_segmenter/selfie_segmenter/float16/1/selfie_segmenter.tflite selfie.tflite 191ac9529ae506ee0beefa6b2c945a172dab9d07d1e802a290a4e4038226658b
