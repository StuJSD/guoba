#!/usr/bin/env bash
# OPS-20261206-002：服务器本地拉源码 -> 编译 -> 打包镜像 -> 推内网 Registry -> k3s 重新部署。
# 在 k3s-server-1（192.168.1.61）以 root 运行：
#   bash /opt/guoba/guoba-local-build.sh [commit-sha]
# 不传 SHA 时取 GitHub main 分支最新 commit。
set -euo pipefail

REPO="StuJSD/guoba"
REGISTRY="192.168.1.61:30500"
BASE_DIR="/mnt/guoba-data/build"
KANIKO_IMAGE="gcr.m.daocloud.io/kaniko-project/executor:latest"
MAVEN_IMAGE="docker.io/library/maven:3.9-eclipse-temurin-25"

if [ $# -ge 1 ] && [ -n "$1" ]; then
  SHA="$1"
else
  SHA="$(curl -fsSL --connect-timeout 10 --retry 5 --retry-all-errors --retry-delay 3 --max-time 60 \
    "https://api.github.com/repos/${REPO}/commits/main" | grep -m1 '"sha":' | cut -d '"' -f4)"
fi
SHORT="${SHA:0:12}"
TAG="sha-${SHA}"
IMAGE="${REGISTRY}/gateway-minimal:${TAG}"
SRC_DIR="${BASE_DIR}/src-${SHORT}"
BUILD_POD="guoba-build-${SHORT}"
IMAGE_POD="guoba-image-${SHORT}"

echo "[1/6] source ${SHA}"
mkdir -p "$BASE_DIR"
curl -fsSL --connect-timeout 10 --retry 5 --retry-all-errors --retry-delay 3 --max-time 300 \
  "https://codeload.github.com/${REPO}/tar.gz/${SHA}" -o "${BASE_DIR}/src-${SHORT}.tar.gz"
rm -rf "$SRC_DIR"
mkdir -p "$SRC_DIR"
tar -xzf "${BASE_DIR}/src-${SHORT}.tar.gz" -C "$SRC_DIR" --strip-components=1
chmod -R a+rX "$SRC_DIR"
test -f "$SRC_DIR/services/gateway-minimal/pom.xml"

echo "[2/6] maven build (cpu<=1.5, mem<=1500Mi)"
kubectl delete pod "$BUILD_POD" --ignore-not-found=true >/dev/null
kubectl apply -f - <<EOF
apiVersion: v1
kind: Pod
metadata:
  name: ${BUILD_POD}
  namespace: default
  labels:
    app: guoba-build
spec:
  restartPolicy: Never
  nodeSelector:
    kubernetes.io/hostname: k3s-server-1
  containers:
    - name: maven
      image: ${MAVEN_IMAGE}
      imagePullPolicy: IfNotPresent
      command: ["sh", "-c"]
      args: ["cd /work/services/gateway-minimal && mvn -B -ntp clean package"]
      env:
        - name: MAVEN_OPTS
          value: "-Xmx900m -XX:MaxMetaspaceSize=320m"
      resources:
        requests:
          cpu: 200m
          memory: 1Gi
        limits:
          cpu: 1500m
          memory: 1500Mi
      volumeMounts:
        - name: src
          mountPath: /work
  volumes:
    - name: src
      hostPath:
        path: ${SRC_DIR}
        type: Directory
EOF
for _ in $(seq 1 240); do
  phase="$(kubectl get pod "$BUILD_POD" -o jsonpath='{.status.phase}' 2>/dev/null || true)"
  case "$phase" in
    Succeeded) break ;;
    Failed) kubectl logs "$BUILD_POD" --tail=200 || true; echo "maven build failed" >&2; exit 1 ;;
  esac
  sleep 2
done
if [ "$phase" != "Succeeded" ]; then echo "maven build timeout: $phase" >&2; exit 1; fi
kubectl logs "$BUILD_POD" > "${BASE_DIR}/build-${SHORT}.log" 2>&1 || true
tail -12 "${BASE_DIR}/build-${SHORT}.log"
JAR="$SRC_DIR/services/gateway-minimal/target/gateway-minimal-0.0.1-SNAPSHOT.jar"
test -s "$JAR"

echo "[3/6] kaniko build + push ${IMAGE}"
kubectl delete pod "$IMAGE_POD" --ignore-not-found=true >/dev/null
kubectl apply -f - <<EOF
apiVersion: v1
kind: Pod
metadata:
  name: ${IMAGE_POD}
  namespace: default
  labels:
    app: guoba-image-build
spec:
  restartPolicy: Never
  nodeSelector:
    kubernetes.io/hostname: k3s-server-1
  containers:
    - name: kaniko
      image: ${KANIKO_IMAGE}
      imagePullPolicy: IfNotPresent
      args:
        - --context=dir:///work/services/gateway-minimal
        - --dockerfile=Dockerfile
        - --destination=${IMAGE}
        - --registry-mirror=docker.m.daocloud.io
        - --skip-default-registry-fallback
        - --insecure
        - --insecure-registry=${REGISTRY}
        - --cache=false
        - --compressed-caching=false
        - --single-snapshot
      resources:
        requests:
          cpu: 200m
          memory: 512Mi
        limits:
          cpu: 1000m
          memory: 1200Mi
      volumeMounts:
        - name: src
          mountPath: /work
  volumes:
    - name: src
      hostPath:
        path: ${SRC_DIR}
        type: Directory
EOF
for _ in $(seq 1 900); do
  phase="$(kubectl get pod "$IMAGE_POD" -o jsonpath='{.status.phase}' 2>/dev/null || true)"
  case "$phase" in
    Succeeded) break ;;
    Failed) kubectl logs "$IMAGE_POD" --tail=200 || true; echo "image build/push failed" >&2; exit 1 ;;
  esac
  sleep 2
done
if [ "$phase" != "Succeeded" ]; then echo "image build timeout: $phase" >&2; exit 1; fi
kubectl logs "$IMAGE_POD" > "${BASE_DIR}/image-${SHORT}.log" 2>&1 || true
grep -E "Pushing|pushed|mounted|ERROR" "${BASE_DIR}/image-${SHORT}.log" | tail -12 || true

echo "[4/6] verify registry manifest"
curl -fsS -H 'Accept: application/vnd.oci.image.manifest.v1+json,application/vnd.oci.image.index.v1+json,application/vnd.docker.distribution.manifest.v2+json' \
  "http://${REGISTRY}/v2/gateway-minimal/manifests/${TAG}" -o /dev/null
echo "manifest OK: ${IMAGE}"

echo "[5/6] deploy ${IMAGE}"
sed "s|^[[:space:]]*image: .*|          image: ${IMAGE}|" \
  "$SRC_DIR/deploy/k3s/gateway-minimal.yaml" > "${BASE_DIR}/gateway-minimal-${SHORT}.yaml"
grep -n 'image:' "${BASE_DIR}/gateway-minimal-${SHORT}.yaml"
kubectl apply -f "${BASE_DIR}/gateway-minimal-${SHORT}.yaml"
kubectl rollout status deployment/gateway-minimal --timeout=240s

echo "[6/6] health check"
for _ in $(seq 1 30); do
  code="$(curl -sS -o /tmp/guoba-health-body -w '%{http_code}' --max-time 5 http://127.0.0.1:30080/actuator/health || true)"
  body="$(cat /tmp/guoba-health-body 2>/dev/null || true)"
  if [ "$code" = "200" ] && echo "$body" | grep -q '"status":"UP"'; then break; fi
  sleep 2
done
echo "http_code=${code} body=${body}"
[ "$code" = "200" ] && echo "$body" | grep -q '"status":"UP"'
echo "DONE image=${IMAGE} sha=${SHA}"
