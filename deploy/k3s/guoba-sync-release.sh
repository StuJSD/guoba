#!/usr/bin/env bash
set -euo pipefail

ARCHIVE_URL="https://github.com/StuJSD/guoba/releases/download/v0.0.1/gateway-minimal.tar"
MANIFEST_URL="https://raw.githubusercontent.com/StuJSD/guoba/main/deploy/k3s/gateway-minimal.yaml"
ARCHIVE="/tmp/guoba-gateway-minimal.tar"
MANIFEST="/tmp/guoba-gateway-minimal.yaml"

/usr/bin/curl -fsSL "$ARCHIVE_URL" -o "$ARCHIVE"
/usr/local/bin/ctr -n k8s.io images import "$ARCHIVE"

/usr/bin/curl -fsSL "$MANIFEST_URL" -o "$MANIFEST"
/usr/local/bin/kubectl apply -f "$MANIFEST"

echo "guoba release sync completed"
