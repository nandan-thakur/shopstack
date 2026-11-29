#!/usr/bin/env bash
# Phase 1 demo: happy path + failure cases. Both services must be running.
set -u
U=${USER_SERVICE:-http://localhost:8081}
O=${ORDER_SERVICE:-http://localhost:8082}
A=${AUTH_SERVICE:-http://localhost:8084}
EMAIL="demo-$(date +%s)@example.com"
curl -s -X POST $A/auth/register -H 'Content-Type: application/json' -d "{\"name\":\"Demo\",\"email\":\"$EMAIL\",\"password\":\"correct horse\"}" > /dev/null
TOKEN=$(curl -s -X POST $A/auth/login -H 'Content-Type: application/json' -d "{\"email\":\"$EMAIL\",\"password\":\"correct horse\"}" | sed -E 's/.*"token":"([^"]+)".*/\1/')

run() { echo; echo "\$ $*"; eval "$*" ; echo; }

run "curl -s -w ' [%{http_code}]' -H "Authorization: Bearer $TOKEN" -X POST $U/users -H 'Content-Type: application/json' -d '{\"name\":\"Demo User\",\"email\":\"demo@example.com\"}'"
run "curl -s -w ' [%{http_code}]' -H "Authorization: Bearer $TOKEN" -X POST $U/users -H 'Content-Type: application/json' -d '{\"name\":\"Dup\",\"email\":\"demo@example.com\"}'"
run "curl -s -w ' [%{http_code}]' -H "Authorization: Bearer $TOKEN" -X POST $U/users -H 'Content-Type: application/json' -d '{\"name\":\"\",\"email\":\"bad\"}'"
run "curl -s -w ' [%{http_code}]' $U/users/1"
run "curl -s -w ' [%{http_code}]' $U/users/999"
run "curl -s -w ' [%{http_code}]' -H "Authorization: Bearer $TOKEN" -X POST $O/orders -H 'Content-Type: application/json' -d '{\"userId\":1,\"productName\":\"Keyboard\",\"quantity\":1,\"unitPrice\":99.99}'"
run "curl -s -w ' [%{http_code}]' -H "Authorization: Bearer $TOKEN" -X POST $O/orders -H 'Content-Type: application/json' -d '{\"userId\":999,\"productName\":\"Ghost\",\"quantity\":1,\"unitPrice\":1}'"
run "curl -s -w ' [%{http_code}]' '$O/orders?userId=1&page=0&size=5'"
run "curl -s -w ' [%{http_code}]' -X POST '$O/demo/seed?users=50&ordersPerUser=20'"
run "curl -s -w ' [%{http_code}]' '$O/demo/n-plus-one?users=20'"
run "curl -s -w ' [%{http_code}]' '$O/demo/index-comparison?userId=1&lookups=30'"
