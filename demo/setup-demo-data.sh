#!/usr/bin/env bash
# Prepares this computer for the AstroPlan live demo (macOS / Linux).
#
# 1. Copies the demo seed files in demo/seed/ into the folders AstroPlan reads at startup:
#      demo/seed/astroplan/*.json          -> ~/.astroplan/
#      demo/seed/satellite-tracker/*.json  -> ~/.satellite-tracker/
#    An existing file is first renamed to <name>.bak-<timestamp>, so no data is lost.
#    Run the script again at any time to reset the demo to the same starting state.
# 2. Reports whether NASA_API_KEY and N2YO_API_KEY are available (values are never printed).
# 3. Reports which Java version is on the PATH.
#
# Usage: bash demo/setup-demo-data.sh
set -euo pipefail

script_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
repo_root="$(dirname "$script_dir")"
stamp="$(date +%Y%m%d-%H%M%S)"

install_seed() {
    local source="$script_dir/seed/$1"
    local destination="$HOME/$2"
    [ -d "$source" ] || return 0
    mkdir -p "$destination"
    for file in "$source"/*.json; do
        [ -e "$file" ] || continue
        local target="$destination/$(basename "$file")"
        if [ -e "$target" ]; then
            mv "$target" "$target.bak-$stamp"
            echo "  backed up old $(basename "$file") -> $target.bak-$stamp"
        fi
        cp "$file" "$target"
        echo "  installed $target"
    done
}

echo "== 1. Demo data =="
install_seed astroplan .astroplan
install_seed satellite-tracker .satellite-tracker

echo "== 2. API keys =="
env_file="$repo_root/.env"
for name in NASA_API_KEY N2YO_API_KEY; do
    if [ -n "${!name:-}" ]; then
        echo "  $name : OK (environment variable)"
    elif [ -f "$env_file" ] && grep -Eq "^[[:space:]]*$name[[:space:]]*=[[:space:]]*[^[:space:]]" "$env_file"; then
        echo "  $name : OK (.env file)"
    else
        echo "  $name : MISSING -> add it to $env_file (copy .env.example), or paste it into the in-app Connect panel"
    fi
done

echo "== 3. Java =="
if command -v java >/dev/null 2>&1; then
    echo "  $(java -version 2>&1 | head -n 1)  (AstroPlan needs Java 11 or newer)"
else
    echo "  java not found on PATH (fine if your IDE provides a JDK)"
fi

echo "Done. Now launch app.AstroPlanApplication (see demo/README.md)."
