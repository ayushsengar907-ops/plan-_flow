#!/bin/bash
set -e
cd "$(dirname "$0")/.."
chmod +x gradlew

if [ "$1" = "package" ]; then
    echo "Building PlanFlow MacBook installer (.dmg)..."
    ./gradlew -p desktop packageDmg
    echo ""
    echo "Built .dmg can be found in:"
    echo "  desktop/build/compose/binaries/main/dmg/"
    open desktop/build/compose/binaries/main/dmg/ || true
else
    echo "Launching PlanFlow Desktop on MacBook..."
    ./gradlew -p desktop run
fi
