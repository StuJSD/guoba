#!/usr/bin/env bash
# 集中日志索引生命周期配置：每天一个 guoba-{env}-YYYY.MM.dd 索引，保留 7 天。
# 在可访问 ES 的机器执行：bash setup-ilm.sh
set -euo pipefail
ES="${ES:-http://192.168.1.64:9200}"

curl -fsS -X PUT "$ES/_ilm/policy/guoba-logs-policy" -H 'Content-Type: application/json' -d '{
  "policy": {
    "phases": {
      "delete": { "min_age": "7d", "actions": { "delete": {} } }
    }
  }
}'
echo

curl -fsS -X PUT "$ES/_index_template/guoba-logs" -H 'Content-Type: application/json' -d '{
  "index_patterns": ["guoba-*"],
  "priority": 100,
  "template": {
    "settings": {
      "index.lifecycle.name": "guoba-logs-policy",
      "number_of_shards": 1,
      "number_of_replicas": 0
    },
    "mappings": {
      "properties": {
        "@timestamp": { "type": "date" },
        "trace.id": { "type": "keyword" },
        "span.id": { "type": "keyword" },
        "env": { "type": "keyword" },
        "log.level": { "type": "keyword" },
        "log.logger": { "type": "keyword" },
        "service.name": { "type": "keyword" },
        "message": { "type": "text" }
      }
    }
  }
}'
echo
echo "ILM policy + index template installed"
