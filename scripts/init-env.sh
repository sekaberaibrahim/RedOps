#!/usr/bin/env sh
set -eu

ENV_FILE="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)/../.env"
if [ -f "$ENV_FILE" ] && [ "${1:-}" != "--force" ]; then
  echo "An .env file already exists. Use --force to replace it." >&2
  exit 1
fi

if command -v openssl >/dev/null 2>&1; then
  new_secret() { openssl rand -hex 32; }
else
  echo "openssl is required to generate secrets." >&2
  exit 1
fi

TENANT_ID=$(python3 -c 'import uuid; print(uuid.uuid4())')
cat > "$ENV_FILE" <<EOF
REDOPS_DB_PASSWORD=$(new_secret)
REDOPS_REDIS_PASSWORD=$(new_secret)
REDOPS_ADMIN_USERNAME=admin
REDOPS_ADMIN_PASSWORD=$(new_secret)
REDOPS_BOOTSTRAP_TENANT_ID=$TENANT_ID
REDOPS_BOOTSTRAP_EMAIL=admin@local.redops.invalid
REDOPS_BOOTSTRAP_PASSWORD=$(new_secret)
SERVER_PORT=8080
EOF

chmod 600 "$ENV_FILE"
echo "Created $ENV_FILE with cryptographically random secrets."
