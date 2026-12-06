#!/usr/bin/env bash
set -euo pipefail

ARCHIVE_URL="https://github.com/StuJSD/guoba/releases/download/v0.0.1/gateway-minimal.tar"
MANIFEST_URL="https://raw.githubusercontent.com/StuJSD/guoba/main/deploy/k3s/gateway-minimal.yaml"
ARCHIVE="/tmp/guoba-gateway-minimal.tar"
MANIFEST="/tmp/guoba-gateway-minimal.yaml"

/usr/bin/curl -fsSL --connect-timeout 10 --max-time 60 --retry 5 --retry-all-errors --retry-delay 3 "$MANIFEST_URL" -o "$MANIFEST"
IMAGE_REF=$(grep -m1 'image:' "$MANIFEST" | sed 's/.*image:[[:space:]]*//')

if /usr/local/bin/ctr -n k8s.io images ls | grep -Fq "$IMAGE_REF"; then
  /usr/local/bin/kubectl apply -f "$MANIFEST"
  echo "guoba release sync completed: ${IMAGE_REF} already imported"
  exit 0
fi

/usr/bin/curl -fsSL --connect-timeout 10 --max-time 120 --retry 5 --retry-all-errors --retry-delay 3 "$ARCHIVE_URL" -o "$ARCHIVE"
/usr/local/bin/ctr -n k8s.io images import "$ARCHIVE"
/usr/local/bin/kubectl apply -f "$MANIFEST"

echo "guoba release sync completed: imported ${IMAGE_REF}"
