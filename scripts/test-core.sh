#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
javac -encoding UTF-8 -d "$tmp" app/src/main/java/pl/cinderdepths/game/Game.java tests/CoreTest.java
java -cp "$tmp" pl.cinderdepths.game.CoreTest
