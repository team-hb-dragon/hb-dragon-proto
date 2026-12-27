#!/bin/bash
set -e

cd "$(dirname "$0")/.."
rm -rf java/src csharp/Generated
buf generate
