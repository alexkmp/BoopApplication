#!/usr/bin/env bash
set -euo pipefail

# R2: public OAuth2 client for Swagger UI / future SPA.
# Usage:
#   set -a; . ./.env; set +a
#   scripts/keycloak-r2-setup.sh
#
# Required env: KC_ADMIN_USERNAME, KC_ADMIN_PASSWORD.
# Optional env: KC_URL (default http://localhost:8080), KC_REALM (default boop-app-realm).

KC_URL="${KC_URL:-http://localhost:8080}"
KC_REALM="${KC_REALM:-boop-app-realm}"
: "${KC_ADMIN_USERNAME:?KC_ADMIN_USERNAME is required}"
: "${KC_ADMIN_PASSWORD:?KC_ADMIN_PASSWORD is required}"

TOKEN=$(curl -fsS --max-time 10 \
  "${KC_URL}/realms/master/protocol/openid-connect/token" \
  -d grant_type=password \
  -d client_id=admin-cli \
  -d username="${KC_ADMIN_USERNAME}" \
  -d password="${KC_ADMIN_PASSWORD}" \
  | python3 -c 'import json,sys; print(json.load(sys.stdin)["access_token"])')

AUTH_HEADER="Authorization: Bearer ${TOKEN}"
EXISTING=$(curl -fsS --max-time 10 -H "${AUTH_HEADER}" \
  "${KC_URL}/admin/realms/${KC_REALM}/clients?clientId=boop-spa-client")
CLIENT_UUID=$(printf '%s' "${EXISTING}" | python3 -c 'import json,sys; d=json.load(sys.stdin); print(d[0]["id"] if d else "")')

PAYLOAD=$(cat <<'JSON'
{
  "clientId": "boop-spa-client",
  "name": "Boop SPA Client",
  "enabled": true,
  "protocol": "openid-connect",
  "publicClient": true,
  "standardFlowEnabled": true,
  "implicitFlowEnabled": false,
  "directAccessGrantsEnabled": false,
  "serviceAccountsEnabled": false,
  "fullScopeAllowed": true,
  "redirectUris": [
    "https://localhost:8443/bff-owner/openapi/swagger-ui/oauth2-redirect.html",
    "https://localhost:8444/bff-specialist/openapi/swagger-ui/oauth2-redirect.html",
    "https://localhost:8443/openapi/swagger-ui/oauth2-redirect.html",
    "https://localhost:8444/openapi/swagger-ui/oauth2-redirect.html"
  ],
  "webOrigins": [
    "https://localhost:8443",
    "https://localhost:8444"
  ],
  "attributes": {
    "pkce.code.challenge.method": "S256",
    "post.logout.redirect.uris": "https://localhost:8443/*;https://localhost:8444/*"
  }
}
JSON
)

if [ -n "${CLIENT_UUID}" ]; then
  curl -fsS --max-time 10 -X PUT \
    -H "${AUTH_HEADER}" -H 'Content-Type: application/json' \
    --data-binary "${PAYLOAD}" \
    "${KC_URL}/admin/realms/${KC_REALM}/clients/${CLIENT_UUID}" >/dev/null
  echo "updated client boop-spa-client (${CLIENT_UUID})"
else
  curl -fsS --max-time 10 -X POST \
    -H "${AUTH_HEADER}" -H 'Content-Type: application/json' \
    --data-binary "${PAYLOAD}" \
    "${KC_URL}/admin/realms/${KC_REALM}/clients" >/dev/null
  echo "created client boop-spa-client"
fi

curl -fsS --max-time 10 -H "${AUTH_HEADER}" \
  "${KC_URL}/admin/realms/${KC_REALM}/clients?clientId=boop-spa-client" \
  | python3 -c 'import json,sys; c=json.load(sys.stdin)[0]; print({k:c.get(k) for k in ("clientId","publicClient","standardFlowEnabled","directAccessGrantsEnabled","fullScopeAllowed","redirectUris")})'
