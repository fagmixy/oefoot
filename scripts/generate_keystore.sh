#!/usr/bin/env bash
set -euo pipefail

# Generates a persistent upload keystore matching app/build.gradle.kts (keyAlias = "upload").
# Never commit the generated .jks file; paste KEYSTORE_BASE64, STORE_PASSWORD, and KEY_PASSWORD
# into GitHub -> Settings -> Secrets and variables -> Actions.

OUT_FILE="${1:-my-upload-key.jks}"

if [ -z "${STORE_PASSWORD:-}" ] || [ -z "${KEY_PASSWORD:-}" ]; then
  echo "Usage: STORE_PASSWORD='...' KEY_PASSWORD='...' bash scripts/generate_keystore.sh" >&2
  exit 1
fi

keytool -genkeypair -v \
  -keystore "$OUT_FILE" \
  -alias upload \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -storepass "$STORE_PASSWORD" \
  -keypass "$KEY_PASSWORD" \
  -dname "CN=OEFoot, OU=TV, O=OEFoot, L=Casablanca, ST=Casablanca, C=MA"

echo ""
echo "=== KEYSTORE_BASE64 (copy single line into GitHub Secret KEYSTORE_BASE64) ==="
base64 -w 0 "$OUT_FILE" 2>/dev/null || base64 "$OUT_FILE" | tr -d '\n'
echo ""
echo "=== Remember to delete $OUT_FILE locally after saving your backup securely ==="
