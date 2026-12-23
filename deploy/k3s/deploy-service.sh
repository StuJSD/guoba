#!/usr/bin/env bash
# OPS-20261210-001：guoba 单服务部署脚本（参数化版，取代 guoba-local-build.sh）
# 在 k3s-server-1（192.168.1.61）以 root 运行：
#   bash deploy-service.sh <service> [commit-sha]
#   bash deploy-service.sh                      # 打印用法，退出码 2
# 不传 SHA 时取 GitHub main 分支最新 commit。
# 链路：拉源码 → 聚合构建 → kaniko 打镜像 → 推内网 Registry 2 → apply 清单 → health 验收
# 约定：服务名 = services/<service>/ 目录名 = deploy/k3s/<service>.yaml 清单名 = 镜像名
# 一次性构建用 batch/v1 Job（Pod 不支持 ttlSecondsAfterFinished）：Job 自带 TTL 回收，
# 脚本任何退出路径再主动删一次，避免 Completed 构建对象在集群里堆积。
set -euo pipefail

REPO="StuJSD/guoba"
REGISTRY="192.168.1.61:30500"
BASE_DIR="/mnt/guoba-data/build"
KANIKO_IMAGE="gcr.m.daocloud.io/kaniko-project/executor:latest"
MAVEN_IMAGE="docker.io/library/maven:3.9-eclipse-temurin-25"
NODE="k3s-server-1"
HEALTH_URL="${HEALTH_URL:-}"
MAVEN_GOALS="${MAVEN_GOALS:-clean package}"

usage() {
  cat >&2 <<'EOF'
用法: bash deploy-service.sh <service> [commit-sha]

  service      服务名，须同时满足：services/<service>/ 存在、deploy/k3s/<service>.yaml 存在、
               镜像名 192.168.1.61:30500/<service> 可用
  commit-sha   可选，commit SHA；本仓库为 SHA-256 格式（64 位），省略则取 GitHub main 最新

示例:
  bash deploy-service.sh gateway-minimal
  bash deploy-service.sh gateway-minimal a06f60d190f1166fc56f58a78db7c8a56a4dbb591afdcfdccb6770c8eb6ccdd3

环境变量（可选）:
  HEALTH_URL   覆盖验收地址，默认按被部署服务的 ClusterIP 探测 /actuator/health
  MAVEN_GOALS  覆盖 Maven 目标，默认 "clean package"（含单元测试）
EOF
}

if [ $# -lt 1 ] || [ -z "${1:-}" ]; then
  usage
  exit 2
fi

SERVICE="$1"
if ! printf '%s' "$SERVICE" | grep -qE '^[a-z0-9][a-z0-9-]*$'; then
  echo "非法服务名: ${SERVICE}（只允许小写字母、数字、连字符，且不以连字符开头）" >&2
  exit 2
fi

if [ $# -ge 2 ] && [ -n "${2:-}" ]; then
  SHA="$2"
else
  # 先落盘再解析：grep -m1 会提前关管道，curl 写管道时会报 (23) 并在 pipefail 下让整条失败
  COMMIT_JSON="${BASE_DIR}/latest-commit.json"
  curl -fsSL --connect-timeout 10 --retry 5 --retry-all-errors --retry-delay 3 --max-time 60 \
    "https://api.github.com/repos/${REPO}/commits/main" -o "$COMMIT_JSON"
  SHA="$(grep -m1 '"sha":' "$COMMIT_JSON" | cut -d '"' -f4)"
fi
# 仓库为 SHA-256 对象格式，commit SHA 为 64 位；兼容 40 位的 SHA-1 仓库
if ! printf '%s' "$SHA" | grep -qE '^([0-9a-f]{40}|[0-9a-f]{64})$'; then
  echo "非法 commit SHA（需 40 位或 64 位十六进制，本仓库为 64 位）: ${SHA}" >&2
  exit 2
fi

SHORT="${SHA:0:12}"
TAG="sha-${SHA}"
IMAGE="${REGISTRY}/${SERVICE}:${TAG}"
SRC_DIR="${BASE_DIR}/src-${SHORT}"
BUILD_JOB="guoba-build-${SERVICE}-${SHORT}"
IMAGE_JOB="guoba-image-${SERVICE}-${SHORT}"
MANIFEST_REL="deploy/k3s/${SERVICE}.yaml"

# 任何退出路径都删本次两个 Job（级联删其 Pod）；TTL 为进程被强杀等极端情况兜底
cleanup_build_jobs() {
  kubectl delete job "$BUILD_JOB" "$IMAGE_JOB" --ignore-not-found=true >/dev/null 2>&1 || true
}
on_terminate() {
  cleanup_build_jobs
  exit 143
}
trap cleanup_build_jobs EXIT
# SSH 断开/手动中断时 bash 默认不触发 EXIT trap，需显式捕获
trap on_terminate HUP INT TERM

# Job 创建的 Pod 名带随机后缀，按 job-name label 取实际 Pod 名
job_pod() {
  kubectl get pods -l "job-name=$1" -o jsonpath='{.items[0].metadata.name}' 2>/dev/null || true
}

echo "[1/6] source ${REPO}@${SHA} service=${SERVICE}"
mkdir -p "$BASE_DIR"
curl -fsSL --connect-timeout 10 --retry 5 --retry-all-errors --retry-delay 3 --max-time 300 \
  "https://codeload.github.com/${REPO}/tar.gz/${SHA}" -o "${BASE_DIR}/src-${SHORT}.tar.gz"
rm -rf "$SRC_DIR"
mkdir -p "$SRC_DIR"
tar -xzf "${BASE_DIR}/src-${SHORT}.tar.gz" -C "$SRC_DIR" --strip-components=1
chmod -R a+rX "$SRC_DIR"

# 服务目录与部署清单在编译前先校验，避免白跑一轮构建
if [ ! -d "$SRC_DIR/services/${SERVICE}" ]; then
  echo "服务目录不存在: services/${SERVICE}（该 commit 里没有这个服务）" >&2
  exit 2
fi
if [ ! -f "$SRC_DIR/${MANIFEST_REL}" ]; then
  echo "部署清单不存在: ${MANIFEST_REL}（服务未登记部署清单）" >&2
  exit 2
fi

# 聚合构建：优先用 services/pom.xml 作 reactor 根，依赖模块由 -am 一并构建；
# 旧 commit（根 POM 尚未下移）回退到单模块构建。
if [ -f "$SRC_DIR/services/pom.xml" ]; then
  MVN_CMD="mvn -B -ntp -Dmaven.repo.local=/m2 -f services/pom.xml -pl ${SERVICE} -am ${MAVEN_GOALS}"
  echo "       build mode=aggregate (services/pom.xml -pl ${SERVICE} -am)"
else
  MVN_CMD="mvn -B -ntp -Dmaven.repo.local=/m2 -f services/${SERVICE}/pom.xml ${MAVEN_GOALS}"
  echo "       build mode=single-module (services/${SERVICE}/pom.xml)"
fi

echo "[2/6] maven build (cpu<=1.5, mem<=1500Mi)"
kubectl delete job "$BUILD_JOB" --ignore-not-found=true >/dev/null 2>&1 || true
kubectl apply -f - <<EOF
apiVersion: batch/v1
kind: Job
metadata:
  name: ${BUILD_JOB}
  namespace: default
spec:
  ttlSecondsAfterFinished: 3600
  backoffLimit: 0
  template:
    metadata:
      labels:
        app: guoba-build
    spec:
      restartPolicy: Never
      nodeSelector:
        kubernetes.io/hostname: ${NODE}
      containers:
        - name: maven
          image: ${MAVEN_IMAGE}
          imagePullPolicy: IfNotPresent
          command: ["sh", "-c"]
          # 完成标记写在 hostPath 上：Job 对象可能被 TTL 回收，标记文件仍在；
          # 且标记只在整条 mvn 命令（含 spring-boot:repackage）成功后才写，避免抓到半成品 jar。
          args: ["cd /work && ${MVN_CMD} && echo OK > /work/.guoba-build-ok"]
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
            - name: m2
              mountPath: /m2
      volumes:
        - name: src
          hostPath:
            path: ${SRC_DIR}
            type: Directory
        - name: m2
          hostPath:
            path: ${BASE_DIR}/m2
            type: DirectoryOrCreate
EOF
# 判成功看 Job 完成标记（写在 hostPath 上，只在 mvn 整条命令成功后生成），
# 不抓半成品 jar；Job 对象状态仅用于快速判失败。
BUILD_MARK="${SRC_DIR}/.guoba-build-ok"
rm -f "$BUILD_MARK"
for _ in $(seq 1 300); do
  if [ -f "$BUILD_MARK" ]; then break; fi
  failed="$(kubectl get job "$BUILD_JOB" -o jsonpath='{.status.failed}' 2>/dev/null || true)"
  if [ "${failed:-0}" -ge 1 ] 2>/dev/null; then
    pod="$(job_pod "$BUILD_JOB")"
    if [ -n "$pod" ]; then kubectl logs "$pod" --tail=200 || true; fi
    echo "maven build failed" >&2
    exit 1
  fi
  sleep 2
done
if [ ! -f "$BUILD_MARK" ]; then
  echo "maven build timeout: 未找到完成标记 ${BUILD_MARK}" >&2
  exit 1
fi
pod="$(job_pod "$BUILD_JOB")"
if [ -n "$pod" ]; then kubectl logs "$pod" > "${BASE_DIR}/build-${SERVICE}-${SHORT}.log" 2>&1 || true; fi
tail -12 "${BASE_DIR}/build-${SERVICE}-${SHORT}.log" 2>/dev/null || true
JAR="$(find "$SRC_DIR/services/${SERVICE}/target" -maxdepth 1 -type f -name '*.jar' \
  ! -name '*-sources.jar' ! -name '*-javadoc.jar' 2>/dev/null | tail -1 || true)"
if [ -z "$JAR" ] || [ ! -s "$JAR" ]; then
  echo "未找到构建产物: services/${SERVICE}/target/*.jar" >&2
  exit 1
fi
echo "       jar=$(basename "$JAR") size=$(stat -c%s "$JAR")"

echo "[3/6] kaniko build + push ${IMAGE}"
# 外网基础镜像源偶发卡在 Unpacking rootfs，单次超时 180s 后重建 Job 重试一次
ACCEPT='application/vnd.oci.image.manifest.v1+json,application/vnd.oci.image.index.v1+json,application/vnd.docker.distribution.manifest.v2+json'
IMAGE_OK=0
for ATTEMPT in 1 2; do
  echo "       attempt ${ATTEMPT}/2"
  kubectl delete job "$IMAGE_JOB" --ignore-not-found=true >/dev/null 2>&1 || true
  kubectl apply -f - <<EOF
apiVersion: batch/v1
kind: Job
metadata:
  name: ${IMAGE_JOB}
  namespace: default
spec:
  ttlSecondsAfterFinished: 3600
  backoffLimit: 0
  template:
    metadata:
      labels:
        app: guoba-image-build
    spec:
      restartPolicy: Never
      nodeSelector:
        kubernetes.io/hostname: ${NODE}
      containers:
        - name: kaniko
          image: ${KANIKO_IMAGE}
          imagePullPolicy: IfNotPresent
          args:
            - --context=dir:///work/services/${SERVICE}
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
  # 判成功看实际产物（registry manifest）——Job 对象可能被回收，轮询其状态会读空死等
  for _ in $(seq 1 90); do
    if curl -fsS -H "Accept: ${ACCEPT}" \
        "http://${REGISTRY}/v2/${SERVICE}/manifests/${TAG}" -o /dev/null 2>/dev/null; then
      IMAGE_OK=1
      break
    fi
    failed="$(kubectl get job "$IMAGE_JOB" -o jsonpath='{.status.failed}' 2>/dev/null || true)"
    if [ "${failed:-0}" -ge 1 ] 2>/dev/null; then break; fi
    sleep 2
  done
  pod="$(job_pod "$IMAGE_JOB")"
  if [ -n "$pod" ]; then kubectl logs "$pod" > "${BASE_DIR}/image-${SERVICE}-${SHORT}.log" 2>&1 || true; fi
  if [ "$IMAGE_OK" -eq 1 ]; then break; fi
  echo "       attempt ${ATTEMPT} 未产出 manifest，重试" >&2
  tail -6 "${BASE_DIR}/image-${SERVICE}-${SHORT}.log" 2>/dev/null || true
done
if [ "$IMAGE_OK" -ne 1 ]; then
  echo "image build/push failed after 2 attempts: ${IMAGE}" >&2
  exit 1
fi
grep -E "Pushing|pushed|mounted|ERROR" "${BASE_DIR}/image-${SERVICE}-${SHORT}.log" 2>/dev/null | tail -12 || true

echo "[4/6] verify registry manifest OK: ${IMAGE}"

echo "[5/6] deploy ${IMAGE}"
# 只替换主容器镜像（首个 image 行），保留 filebeat 等 sidecar 镜像
sed "0,/^[[:space:]]*image: /s|^[[:space:]]*image: .*|          image: ${IMAGE}|" \
  "$SRC_DIR/${MANIFEST_REL}" > "${BASE_DIR}/${SERVICE}-${SHORT}.yaml"
grep -n 'image:' "${BASE_DIR}/${SERVICE}-${SHORT}.yaml"
kubectl apply -f "${BASE_DIR}/${SERVICE}-${SHORT}.yaml"
kubectl rollout status "deployment/${SERVICE}" --timeout=240s

# 默认探测被部署服务自身的 ClusterIP 健康端点；HEALTH_URL 可显式覆盖
if [ -z "$HEALTH_URL" ]; then
  SVC_IP="$(kubectl get svc "$SERVICE" -o jsonpath='{.spec.clusterIP}' 2>/dev/null || true)"
  SVC_PORT="$(kubectl get svc "$SERVICE" -o jsonpath='{.spec.ports[0].port}' 2>/dev/null || true)"
  if [ -z "$SVC_IP" ] || [ -z "$SVC_PORT" ]; then
    echo "未找到服务 ClusterIP: ${SERVICE}" >&2
    exit 1
  fi
  HEALTH_URL="http://${SVC_IP}:${SVC_PORT}/actuator/health"
fi
echo "[6/6] health check ${HEALTH_URL}"
HEALTH_BODY="/tmp/guoba-health-${SERVICE}"
for _ in $(seq 1 30); do
  code="$(curl -sS -o "$HEALTH_BODY" -w '%{http_code}' --max-time 5 "$HEALTH_URL" || true)"
  body="$(cat "$HEALTH_BODY" 2>/dev/null || true)"
  if [ "$code" = "200" ] && echo "$body" | grep -q '"status":"UP"'; then break; fi
  sleep 2
done
echo "http_code=${code} body=${body}"
[ "$code" = "200" ] && echo "$body" | grep -q '"status":"UP"'

printf '%s %s %s %s OK\n' "$(date -Is)" "$SERVICE" "$SHA" "$IMAGE" >> "${BASE_DIR}/deploy.log"
echo "DONE service=${SERVICE} image=${IMAGE} sha=${SHA}"
