#!/usr/bin/env bash
# Phase 2 demo against the gateway. Needs: postgres, kafka, discovery, all services, gateway.
set -u
G=${GATEWAY:-http://localhost:8080}
EMAIL="demo-$(date +%s)@example.com"
curl -s -H "Authorization: Bearer $TOKEN" -X POST $G/auth/register -H 'Content-Type: application/json' -d "{\"name\":\"Demo\",\"email\":\"$EMAIL\",\"password\":\"correct horse\"}" > /dev/null
TOKEN=$(curl -s -H "Authorization: Bearer $TOKEN" -X POST $G/auth/login -H 'Content-Type: application/json' -d "{\"email\":\"$EMAIL\",\"password\":\"correct horse\"}" | sed -E 's/.*"token":"([^"]+)".*/\1/')
run() { echo; echo "\$ $*"; eval "$*"; echo; }

run "curl -s -w ' [%{http_code}]' -H "Authorization: Bearer $TOKEN" -X POST $G/users -H 'Content-Type: application/json' -d '{\"name\":\"Demo\",\"email\":\"demo-p2@example.com\"}'"
run "curl -s -w ' [%{http_code}]' -H "Authorization: Bearer $TOKEN" -X POST $G/orders -H 'Content-Type: application/json' -H 'Idempotency-Key: script-demo-1' -d '{\"userId\":1,\"productName\":\"USB-C hub\",\"quantity\":1,\"unitPrice\":49.99}'"
echo; echo '...waiting 4s for the outbox relay...'; sleep 4
run "curl -s -w ' [%{http_code}]' '$G/notifications?userId=1'"
run "curl -s -i -H "Authorization: Bearer $TOKEN" -X POST $G/orders -H 'Content-Type: application/json' -H 'Idempotency-Key: script-demo-1' -d '{\"userId\":1,\"productName\":\"USB-C hub\",\"quantity\":1,\"unitPrice\":49.99}' | grep -iE '^HTTP|Idempotency-Replayed|\"id\"'"
run "curl -s -w ' [%{http_code}]' -H "Authorization: Bearer $TOKEN" -X POST $G/saga/orders -H 'Content-Type: application/json' -d '{\"userId\":1,\"productName\":\"Desk lamp\",\"quantity\":1,\"unitPrice\":29.99}'"
run "curl -s -w ' [%{http_code}]' -H "Authorization: Bearer $TOKEN" -X POST $G/saga/orders -H 'Content-Type: application/json' -d '{\"userId\":1,\"productName\":\"decline-test keyboard\",\"quantity\":1,\"unitPrice\":50}'"
run "curl -s -w ' [%{http_code}]' -H "Authorization: Bearer $TOKEN" -X POST $G/saga/orders -H 'Content-Type: application/json' -d '{\"userId\":1,\"productName\":\"oos laptop\",\"quantity\":1,\"unitPrice\":999}'"
