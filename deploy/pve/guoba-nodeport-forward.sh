#!/usr/bin/env bash
set -euo pipefail

HOST_IP="192.168.1.6"
NODE_IP="192.168.1.61"
NODEPORT="30080"
NGINX_IP="192.168.1.77"
HTTP_PORT="80"

# Forward the PVE host IP:Port to a target IP:Port (idempotent).
forward() {
  local dport="$1" target_ip="$2" target_port="$3"
  add_rule() {
    local table="$1"
    shift
    if ! iptables -t "$table" -C "$@" 2>/dev/null; then
      iptables -t "$table" -A "$@"
    fi
  }
  add_rule nat PREROUTING -d "$HOST_IP" -p tcp --dport "$dport" \
    -j DNAT --to-destination "${target_ip}:${target_port}"
  add_rule nat OUTPUT -d "$HOST_IP" -p tcp --dport "$dport" \
    -j DNAT --to-destination "${target_ip}:${target_port}"
  add_rule filter FORWARD -d "$target_ip" -p tcp --dport "$target_port" -j ACCEPT
  add_rule filter FORWARD -s "$target_ip" -p tcp --sport "$target_port" -j ACCEPT
  add_rule nat POSTROUTING -d "$target_ip" -p tcp --dport "$target_port" -j MASQUERADE
  echo "forward ${HOST_IP}:${dport} -> ${target_ip}:${target_port} active"
}

# api/gateway: host 30080 -> k3s NodePort 30080
forward "$NODEPORT" "$NODE_IP" "$NODEPORT"
# H5/前端: host 80 -> Nginx LXC (唯一外层入口)
forward "$HTTP_PORT" "$NGINX_IP" "$HTTP_PORT"
