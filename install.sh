#!/bin/bash
set -euo pipefail

check_command() {
    if ! command -v "$1" &> /dev/null; then
        echo "Error: $1 is not installed." >&2
        exit 1
    fi
}

check_command unzip

MAPPINGS_VERSION="1.0.3"

cd "$(dirname "$0")"

rm -rf build_BTW/BTW_dev
rm -rf build_BTW/tmp/BTW_dev

./gradlew --no-daemon downloadAssets

echo "Downloading BTW CE artifacts..."

mkdir -p build_BTW/BTW_dev
mkdir -p custom_mappings
mkdir -p build_BTW/tmp/BTW_dev

./gradlew --no-daemon copyBtwJar

echo "Remapping BTW CE against MC 1.6.4..."

REMAPPER_JAR="libs/tiny-remapper-0.8.6+local-fat.jar"
if [ ! -f "$REMAPPER_JAR" ]; then
    REMAPPER_JAR="build_BTW/tmp/BTW_dev/tiny-remapper-0.8.6-fat.jar"
fi
if [ ! -f "$REMAPPER_JAR" ]; then
    echo "Downloading tiny-remapper from Fabric Maven..."
    curl -fsSL "https://maven.fabricmc.net/net/fabricmc/tiny-remapper/0.8.6/tiny-remapper-0.8.6-fat.jar" -o "$REMAPPER_JAR"
fi

unzip -oq build_BTW/tmp/BTW_dev/BTW-CE-mappings.jar -d custom_mappings

GRADLE_HOME_DIR="${GRADLE_USER_HOME:-$HOME/.gradle}"
rm -f "$GRADLE_HOME_DIR/caches/fabric-loom/1.6.4/minecraft-merged-intermediary.jar"

java -jar "$REMAPPER_JAR" \
    "$GRADLE_HOME_DIR/caches/fabric-loom/1.6.4/minecraft-merged.jar" \
    "$GRADLE_HOME_DIR/caches/fabric-loom/1.6.4/minecraft-merged-intermediary.jar" \
    "$GRADLE_HOME_DIR/caches/fabric-loom/1.6.4/intermediary-v2.tiny" \
    official intermediary > /dev/null

java -jar "$REMAPPER_JAR" \
    "build_BTW/tmp/BTW_dev/BTW-CE-Intermediary.jar" \
    "build_BTW/tmp/BTW_dev/BTW-CE-Named.jar" \
    custom_mappings/mappings/mappings.tiny \
    intermediary named \
    "$GRADLE_HOME_DIR/caches/fabric-loom/1.6.4/minecraft-merged-intermediary.jar" > /dev/null

unzip -oq "$GRADLE_HOME_DIR/caches/fabric-loom/minecraftMaven/net/minecraft/minecraft-merged/1.6.4-btw.community.mappings.1_6_4.$MAPPINGS_VERSION-v2/minecraft-merged-1.6.4-btw.community.mappings.1_6_4.$MAPPINGS_VERSION-v2.jar" -d build_BTW/BTW_dev

unzip -oq "build_BTW/tmp/BTW_dev/BTW-CE-Named.jar" -d build_BTW/BTW_dev

cd build_BTW/BTW_dev
if command -v zip &> /dev/null; then
    zip -rq ../BTW_dev.zip .
else
    jar cMf ../BTW_dev.zip .
fi
cd ..

rm -rf BTW_dev
mkdir -p BTW_dev
mv BTW_dev.zip BTW_dev/BTW_dev.zip
if [ -f tmp/BTW_dev/BTW-CE-Intermediary-javadoc.jar ]; then
    mv tmp/BTW_dev/BTW-CE-Intermediary-javadoc.jar BTW_dev/BTW_dev-javadoc.jar
fi

rm -rf tmp/BTW_dev

echo "BTW CE dev environment ready!"
