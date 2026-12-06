#!/usr/bin/env bash
set -euo pipefail

ARCHIVE_URL="https://github.com/StuJSD/guoba/releases/download/v0.0.1/gateway-minimal.tar"
MANIFEST_URL="https://raw.githubusercontent.com/StuJSD/guoba/main/deploy/k3s/gateway-minimal.yaml"
ARCHIVE="/tmp/guoba-gateway-minimal.tar"
MARKER="/tmp/guoba-gateway-minimal.asset"
MANIFEST="/tmp/guoba-gateway-minimal.yaml"
PARTS=4

CURL_OPTS=(--connect-timeout 10 --retry 8 --retry-all-errors --retry-delay 3)

/usr/bin/curl -fsSL "${CURL_OPTS[@]}" --max-time 60 "${MANIFEST_URL}?ts=$(date +%s)" -o "$MANIFEST"
IMAGE_REF=$(grep -m1 'image:' "$MANIFEST" | sed 's/.*image:[[:space:]]*//')

if /usr/local/bin/ctr -n k8s.io images ls | grep -Fq "$IMAGE_REF"; then
  /usr/local/bin/kubectl apply -f "$MANIFEST"
  echo "guoba release sync completed: ${IMAGE_REF} already imported"
  exit 0
fi

ASSET_SIZE=$(/usr/bin/curl -fsSIL --connect-timeout 10 --retry 2 --retry-all-errors \
  --retry-delay 2 --max-time 20 -H 'User-Agent: guoba-ops' "$ARCHIVE_URL" 2>/dev/null \
  | grep -i '^content-length:' | tail -1 | sed 's/[^0-9]//g' || true)
ASSET_SIZE=$(printf '%s' "$ASSET_SIZE" | sed 's/[^0-9]//g')

if [ -z "$ASSET_SIZE" ]; then
  ASSET_SIZE="137598464"
  echo "using fallback asset size ${ASSET_SIZE}"
fi

MARKER_VALUE="${IMAGE_REF}:${ASSET_SIZE}"
if [ "$(cat "$MARKER" 2>/dev/null || true)" != "$MARKER_VALUE" ]; then
  rm -f "$ARCHIVE" "${ARCHIVE}.part"*
fi

CHUNK_SIZE=$(( (ASSET_SIZE + PARTS - 1) / PARTS ))
PIDS=()
for i in $(seq 0 $((PARTS - 1))); do
  START=$((i * CHUNK_SIZE))
  [ "$START" -lt "$ASSET_SIZE" ] || break
  END=$((START + CHUNK_SIZE - 1))
  [ "$END" -lt "$ASSET_SIZE" ] || END=$((ASSET_SIZE - 1))
  /usr/bin/curl -fsSL "${CURL_OPTS[@]}" --max-time 900 \
    -H 'User-Agent: guoba-ops' \
    -r "${START}-${END}" \
    "$ARCHIVE_URL" -o "${ARCHIVE}.part${i}" &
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
printf '%s' "$MARKER_VALUE" > "$MARKER"
/usr/local/bin/kubectl apply -f "$MANIFEST"

echo "guoba release sync completed: imported ${IMAGE_REF}"
