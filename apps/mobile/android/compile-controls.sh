#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
kotlinc ./*.kt -jvm-target 1.8 -include-runtime -d "${1:?absolute output jar path}"
