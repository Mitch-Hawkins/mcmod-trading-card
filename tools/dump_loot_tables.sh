#!/bin/sh
# Dumps every loot table id the current Minecraft version ships with.
#
# Reads them out of the Minecraft resources artifact that ModDevGradle downloads, so the list is
# always correct for the version this project targets rather than copied from a wiki.
# Run ./gradlew build at least once first, so the artifact exists.
#
# Usage:  sh tools/dump_loot_tables.sh [> tools/vanilla_loot_tables.txt]

set -e
root=$(cd "$(dirname "$0")/.." && pwd)
jar=$(find "$root/build/moddev/artifacts" -name '*client-extra*.jar' 2>/dev/null | head -1)

if [ -z "$jar" ]; then
    echo "No Minecraft resources artifact found. Run ./gradlew build first." >&2
    exit 1
fi

# Mojang ships experimental datapacks (e.g. trade_rebalance) inside the jar that override some
# tables under a nested path. Those are the same ids, so strip the prefix and de-duplicate.
unzip -l "$jar" \
    | grep -oE 'data/minecraft/loot_table/[^ ]*\.json' \
    | sed 's|.*data/minecraft/loot_table/||; s|\.json$||; s|^|minecraft:|' \
    | sort -u
