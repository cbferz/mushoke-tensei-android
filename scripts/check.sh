#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
pkg=com/cbferz/mushokutensei
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -source 17 -target 17 -d "$out" \
    app/src/main/java/"$pkg"/{Gates,GateMenu,Trail,GateScene,Motion,Pulse,Figures,CrownScene,Arts,Reign,Chronicle,Crowns,Vault,Blade,Duel,Sanctum,Journey,Forge,Atlas,Isles,Ledger,Aim,Actors,Architecture,Battle,Book,Guild,Grimoire,Effects,Controls,Game,Hero,Hud,Math3,Mesh,Progress,Scenery,Valley}.java \
    app/src/test/java/"$pkg"/{Checks,CampaignChecks}.java
java -cp "$out" com.cbferz.mushokutensei.Checks
