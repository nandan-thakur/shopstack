#!/usr/bin/env bash
# Phase 4 demo against the gateway: JWT auth, 401/201 split, Mongo notifications, nginx LB sample.
# Needs: compose infra (incl. mongo + nginx), discovery, auth/user/order/notification services, gateway,
# and the second instances (SERVER_PORT=8091/8092) for the LB section.
set -u
G=${GATEWAY:-http://localhost:8080}
N=${NGINX:-http://localhost:80}
EMAIL="demo-p4-$(date +%s)@example.com"
run() { echo; echo "\$ $*"; eval "$*"; echo; }

echo '== auth: register, login =='
run "curl -s -w ' [%{http_code}]' -X POST $G/auth/register -H 'Content-Type: application/json' -d '{\"name\":\"Demo P4\",\"email\":\"$EMAIL\",\"password\":\"correct horse\"}'"
TOKEN=$(curl -s -X POST $G/auth/login -H 'Content-Type: application/json' -d "{\"email\":\"$EMAIL\",\"password\":\"correct horse\"}" | sed -E 's/.*"token":"([^"]+)".*/\1/')
echo "token: ${TOKEN:0:40}..."

echo '== mutating calls need the token =='
run "curl -s -w ' [%{http_code}]' -X POST $G/orders -H 'Content-Type: application/json' -d '{\"userId\":1,\"productName\":\"Cable\",\"quantity\":1,\"unitPrice\":5}'"
run "curl -s -w ' [%{http_code}]' -X POST $G/orders -H 'Content-Type: application/json' -H \"Authorization: Bearer $TOKEN\" -d '{\"userId\":1,\"productName\":\"Cable\",\"quantity\":1,\"unitPrice\":5}'"

echo '== notification from MongoDB (ObjectId) =='
sleep 4
run "curl -s '$G/notifications?userId=1&size=1'"

echo '== nginx round-robin (needs second instances on 8091/8092) =='
for i in 1 2 3 4; do curl -s -o /dev/null -w "%{http_code} " $N/users/1; done; echo
echo '(see the nginx access log for alternating upstreams)'
