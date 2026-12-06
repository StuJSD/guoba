#!/usr/bin/env bash
set -euo pipefail

RELEASE_API="https://api.github.com/repos/StuJSD/guoba/releases/tags/v0.0.1"
MANIFEST_URL="https://raw.githubusercontent.com/StuJSD/guoba/main/deploy/k3s/gateway-minimal.yaml"
ARCHIVE="/tmp/guoba-gateway-minimal.tar"
MARKER="/tmp/guoba-gateway-minimal.asset"
MANIFEST="/tmp/guoba-gateway-minimal.yaml"
PARTS=4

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
ASSET_SIZE=$(printf '%s\n' "$RELEASE_JSON" | grep -m1 '"size":' | sed 's/[^0-9]//g')

if [ -z "$ASSET_ID" ] || [ -z "$ASSET_SIZE" ]; then
  echo "gateway-minimal.tar asset metadata not found in GitHub Release v0.0.1" >&2
  exit 1
fi

ASSET_URL="https://api.github.com/repos/StuJSD/guoba/releases/assets/${ASSET_ID}"
if [ "$(cat "$MARKER" 2>/dev/null || true)" != "$ASSET_ID" ]; then
  rm -f "$ARCHIVE" "${ARCHIVE}.part"*
fi

CHUNK_SIZE=$(( (ASSET_SIZE + PARTS - 1) / PARTS ))
PIDS=()
for i in $(seq 0 $((PARTS - 1))); do
  START=$((i * CHUNK_SIZE))
  [ "$START" -lt "$ASSET_SIZE" ] || break
  END=$((START + CHUNK_SIZE - 1))
  [ "$END" -lt "$ASSET_SIZE" ] || END=$((ASSET_SIZE - 1))
  /usr/bin/curl -fsSL "${CURL_OPTS[@]}" --max-time 600 \
    -H 'Accept: application/octet-stream' \
    -H 'User-Agent: guoba-ops' \
    -r "${START}-${END}" \
    "$ASSET_URL" -o "${ARCHIVE}.part${i}" &
  PIDS+=("$!")
done

for pid in "${PIDS[@]}"; do
  wait "$pid"
done

: > "$ARCHIVE"
for i in $(seq 0 $((PARTS - 1))); do
  [ -f "${ARCHIVE}.part${i}" ] || continue
  cat "${ARCHIVE}.part${i}" >> "$ARCHIVE"
done
rm -f "${ARCHIVE}.part"*

/usr/local/bin/ctr -n k8s.io images import "$ARCHIVE"
printf '%s' "$ASSET_ID" > "$MARKER"
/usr/local/bin/kubectl apply -f "$MANIFEST"

echo "guoba release sync completed: imported ${IMAGE_REF}"
