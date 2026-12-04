#!/bin/bash
set -e
cd "$(dirname "$0")/.."
chmod +x gradlew

if [ "$1" = "package" ]; then
    echo "Building PlanFlow Chromebook / Linux (.deb) package..."
    ./gradlew -p desktop packageDeb
    echo ""
    echo "Built .deb installer can be found in:"
    echo "  desktop/build/compose/binaries/main/deb/"
    echo "On Chromebook: right-click the .deb file in the Files app -> 'Install with Linux'."
else
    echo "Launching PlanFlow on Chromebook Linux (Crostini)..."
    ./gradlew -p desktop run
fi
