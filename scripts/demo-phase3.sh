#!/usr/bin/env bash
# Phase 3 demo against the gateway: cache-aside + invalidation, then the rate-limit burst.
# Needs: postgres, kafka, redis, zipkin, discovery, user-service, order-service, gateway.
# The circuit-breaker demo needs user-service stopped, so it stays manual (see docs/testing.md).
set -u
G=${GATEWAY:-http://localhost:8080}
EMAIL="demo-$(date +%s)@example.com"
curl -s -H "Authorization: Bearer $TOKEN" -X POST $G/auth/register -H 'Content-Type: application/json' -d "{\"name\":\"Demo\",\"email\":\"$EMAIL\",\"password\":\"correct horse\"}" > /dev/null
TOKEN=$(curl -s -H "Authorization: Bearer $TOKEN" -X POST $G/auth/login -H 'Content-Type: application/json' -d "{\"email\":\"$EMAIL\",\"password\":\"correct horse\"}" | sed -E 's/.*"token":"([^"]+)".*/\1/')
run() { echo; echo "\$ $*"; eval "$*"; echo; }

EMAIL="demo-p3-$(date +%s)@example.com"

echo '== setup: a fresh user =='
run "curl -s -w ' [%{http_code}]' -H "Authorization: Bearer $TOKEN" -X POST $G/users -H 'Content-Type: application/json' -d '{\"name\":\"Cache Demo\",\"email\":\"$EMAIL\"}'"

echo '== cache-aside: first read MISS, second HIT =='
run "curl -s -i $G/users/1 | grep -iE '^HTTP|X-Cache'"
run "curl -s -i $G/users/1 | grep -iE '^HTTP|X-Cache'"

echo '== invalidation: update evicts, next read is a MISS with the new name =='
run "curl -s -H "Authorization: Bearer $TOKEN" -X PUT $G/users/1 -H 'Content-Type: application/json' -d '{\"name\":\"Cache Demo (updated)\"}'"
run "curl -s -i $G/users/1 | grep -iE '^HTTP|X-Cache|\"name\"'"

echo '== rate limit: 5 orders per 10s per user, then 429 =='
for i in 1 2 3 4 5 6 7; do
  curl -s -o /dev/null -w "%{http_code} " -H "Authorization: Bearer $TOKEN" -X POST $G/orders -H 'Content-Type: application/json' \
    -d '{"userId":1,"productName":"Mouse","quantity":1,"unitPrice":25}'
done
echo

echo '== circuit breaker state (stop user-service and repeat to watch it open) =='
run "curl -s $G/demo/circuit-breaker"

echo '== tracing: this order is visible in Zipkin at http://localhost:9411 =='
run "curl -s -w ' [%{http_code}]' -H "Authorization: Bearer $TOKEN" -X POST $G/orders -H 'Content-Type: application/json' -d '{\"userId\":1,\"productName\":\"Traced cable\",\"quantity\":1,\"unitPrice\":5}'"
run "curl -s 'localhost:9411/api/v2/traces?serviceName=order-service&limit=1' | head -c 400"
