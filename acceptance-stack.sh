#!/usr/bin/env bash
# Starts or stops the setup the acceptance tests need: the whole system plus the
# TheMealDB stub (docker-compose.test.yml). Works with Docker or Podman via compose.sh.
#
#   ./acceptance-stack.sh up     fresh start: removes this stack's containers and data, then builds and starts it
#   ./acceptance-stack.sh test   "up", then runs the acceptance tests with mvn (needs Maven on the PATH)
#   ./acceptance-stack.sh down   stops the stack and removes its data
#
# After "up", run the tests from IntelliJ ("Tests > Maven - acceptance tests") or with
#   mvn -pl acceptance-tests -Pacceptance verify
set -euo pipefail
cd "$(dirname "$0")"

FILES=(-f docker-compose.yml -f docker-compose.test.yml)

up() {
  # Fresh data each time: menu items imported from the real TheMealDB would break AT-1.
  ./compose.sh "${FILES[@]}" down -v --remove-orphans
  ./compose.sh "${FILES[@]}" up -d --build
  echo "Waiting for the four services to report UP..."
  for port in 8081 8082 8083 8084; do
    for _ in $(seq 1 90); do
      if curl -fs "http://localhost:${port}/actuator/health" 2>/dev/null | grep -q '"UP"'; then
        echo "  localhost:${port} is UP"
        continue 2
      fi
      sleep 2
    done
    echo "localhost:${port} did not come up; check: ./compose.sh ${FILES[*]} logs" >&2
    exit 1
  done
  echo "The test setup is running. Now run the acceptance tests."
}

case "${1:-up}" in
  up) up ;;
  test)
    up
    if ! command -v mvn >/dev/null 2>&1; then
      echo "Maven (mvn) is not on the PATH; run 'Tests > Maven - acceptance tests' in IntelliJ instead." >&2
      exit 1
    fi
    mvn -pl acceptance-tests -Pacceptance verify
    ;;
  down) ./compose.sh "${FILES[@]}" down -v ;;
  *) echo "Usage: $0 [up|test|down]" >&2; exit 2 ;;
esac
