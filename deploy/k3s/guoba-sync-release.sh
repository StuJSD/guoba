#!/usr/bin/env bash
set -euo pipefail

RELEASE_API="https://api.github.com/repos/StuJSD/guoba/releases/tags/v0.0.1"
MANIFEST_URL="https://raw.githubusercontent.com/StuJSD/guoba/main/deploy/k3s/gateway-minimal.yaml"
ARCHIVE="/tmp/guoba-gateway-minimal.tar"
MARKER="/tmp/guoba-gateway-minimal.asset"
MANIFEST="/tmp/guoba-gateway-minimal.yaml"

CURL_OPTS=(--connect-timeout 10 --retry 5 --retry-all-errors --retry-delay 3)

/usr/bin/curl -fsSL "${CURL_OPTS[@]}" --max-time 60 "$MANIFEST_URL" -o "$MANIFEST"
IMAGE_REF=$(grep -m1 'image:' "$MANIFEST" | sed 's/.*image:[[:space:]]*//')

if /usr/local/bin/ctr -n k8s.io images ls | grep -Fq "$IMAGE_REF"; then
  /usr/local/bin/kubectl apply -f "$MANIFEST"
  echo "guoba release sync completed: ${IMAGE_REF} already imported"
  exit 0
fi

RELEASE_JSON=$(/usr/bin/curl -fsSL "${CURL_OPTS[@]}" --max-time 60 "$RELEASE_API")
ASSET_ID=$(printf '%s\n' "$RELEASE_JSON" \
  | grep -B5 '"name": "gateway-minimal.tar"' \
  | grep -m1 '"id"' \
  | sed 's/[^0-9]//g')

if [ -z "$ASSET_ID" ]; then
  echo "gateway-minimal.tar asset not found in GitHub Release v0.0.1" >&2
  exit 1
fi

if [ "$(cat "$MARKER" 2>/dev/null || true)" != "$ASSET_ID" ]; then
  rm -f "$ARCHIVE"
fi

/usr/bin/curl -fsSL -C - "${CURL_OPTS[@]}" --max-time 1800 \
  -H 'Accept: application/octet-stream' \
  -H 'User-Agent: guoba-ops' \
  "https://api.github.com/repos/StuJSD/guoba/releases/assets/${ASSET_ID}" \
  -o "$ARCHIVE"

/usr/local/bin/ctr -n k8s.io images import "$ARCHIVE"
printf '%s' "$ASSET_ID" > "$MARKER"
/usr/local/bin/kubectl apply -f "$MANIFEST"

echo "guoba release sync completed: imported ${IMAGE_REF}"
