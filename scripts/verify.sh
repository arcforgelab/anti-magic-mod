#!/usr/bin/env bash
# NeoForge may return zero when the GameTest server fails before the first tick.
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p build/reports
gradle=(./gradlew --daemon --no-parallel --max-workers 4 --console=plain)

check_log() {
  local log=$1 expected=$2
  if ! grep -Fq "All $expected required tests passed" "$log" ||
     grep -Eq 'FATAL\]|Mixin apply failed|InjectionError|InvalidMixinException|[1-9][0-9]* required tests failed' "$log"; then
    echo "Missing clean result for $expected required tests in $log" >&2
    return 1
  fi
}
if [[ ${1:-} == --check-log ]]; then check_log "$2" "$3"; exit; fi

"${gradle[@]}" :core:runGameTestServer packageRelease 2>&1 | tee build/reports/core.log
check_log build/reports/core.log 11
for fixture in origins legacy neo extra; do
  python3 scripts/prepare-compat.py "$fixture"
  "${gradle[@]}" --configure-on-demand "-PcompatTest=$fixture" :testmod:runGameTestServer 2>&1 |
    tee "build/reports/$fixture.log"
  check_log "build/reports/$fixture.log" 11
done
python3 scripts/package.py --check
python3 scripts/publish.py --plan
python3 -B scripts/test_release.py
