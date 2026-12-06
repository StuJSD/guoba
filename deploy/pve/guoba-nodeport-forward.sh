#!/usr/bin/env bash
set -euo pipefail

HOST_IP="192.168.1.6"
NODE_IP="192.168.1.61"
PORT="30080"

# Forward the PVE host IP:Port to the k3s server NodePort.
add_rule() {
  local table="$1"
  shift
  if ! iptables -t "$table" -C "$@" 2>/dev/null; then
    iptables -t "$table" -A "$@"
  fi
}

add_rule nat PREROUTING -d "$HOST_IP" -p tcp --dport "$PORT" \
  -j DNAT --to-destination "${NODE_IP}:${PORT}"
add_rule nat OUTPUT -d "$HOST_IP" -p tcp --dport "$PORT" \
  -j DNAT --to-destination "${NODE_IP}:${PORT}"
add_rule filter FORWARD -d "$NODE_IP" -p tcp --dport "$PORT" -j ACCEPT
add_rule filter FORWARD -s "$NODE_IP" -p tcp --sport "$PORT" -j ACCEPT
add_rule nat POSTROUTING -d "$NODE_IP" -p tcp --dport "$PORT" -j MASQUERADE

echo "guoba nodeport forward ${HOST_IP}:${PORT} -> ${NODE_IP}:${PORT} active"
