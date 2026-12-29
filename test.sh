#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
mkdir -p build/tests
javac -encoding UTF-8 --release 11 -d build/tests src/app/plaincalculator/titanium/{Calculator,Units}.java test/Checks.java
java -cp build/tests app.plaincalculator.titanium.Checks
