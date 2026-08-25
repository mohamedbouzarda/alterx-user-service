#!/usr/bin/env bash
# Runs the same pinned Semgrep Community Edition scan locally and in CI.
set -euo pipefail

readonly IMAGE='semgrep/semgrep@sha256:59fbed6127ea7c5dde3ba6a85142733bb20ea9aaa36120c953904f1539aaf66e'
readonly ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

exec docker run --rm \
  --volume "${ROOT_DIR}:/src:ro" \
  --workdir /src \
  "${IMAGE}" \
  semgrep scan \
    --config p/java \
    --config p/owasp-top-ten \
    --metrics=off \
    --error \
    "$@"
