#!/bin/bash
set -e
cd "$(dirname "$0")/.."
chmod +x gradlew

if ! command -v java >/dev/null 2>&1; then
    echo "Java (JDK 17+) was not found in your Chromebook Linux container."
    if command -v apt-get >/dev/null 2>&1; then
        echo "Installing OpenJDK 17 and required graphics libraries..."
        sudo apt-get update
        sudo apt-get install -y openjdk-17-jdk libgl1 libfontconfig1 libxrender1 libxtst6 libxi6
    else
        echo "Please install JDK 17+ and re-run this script."
        exit 1
    fi
fi

# Ensure Crostini uses reliable software rendering unless overridden
if [ -n "${SOMMELIER_VERSION:-}" ] || [ -f /dev/.cros_milestone ]; then
    export PLANFLOW_RENDER_API="${PLANFLOW_RENDER_API:-SOFTWARE}"
fi

if [ "${1:-}" = "package" ]; then
    echo "Building PlanFlow Chromebook / Linux (.deb) package..."
    if command -v apt-get >/dev/null 2>&1 && (! command -v fakeroot >/dev/null 2>&1 || ! command -v objcopy >/dev/null 2>&1 || ! command -v dpkg-deb >/dev/null 2>&1); then
        echo "Installing Debian packaging tools (fakeroot, binutils, dpkg-dev)..."
        sudo apt-get update
        sudo apt-get install -y fakeroot binutils dpkg-dev
    fi
    ./gradlew -p desktop packageDeb --no-daemon
    echo ""
    echo "Built .deb installer can be found in:"
    echo "  desktop/build/compose/binaries/main/deb/"
    echo "On Chromebook: right-click the .deb file in the Files app -> 'Install with Linux'."
else
    echo "Launching PlanFlow on Chromebook Linux (Crostini)..."
    ./gradlew -p desktop run --no-daemon
fi
