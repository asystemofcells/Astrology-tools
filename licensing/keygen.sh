#!/usr/bin/env bash
# Generates the Ed25519 key pair for signing licences.
#   ./keygen.sh [folder]        default folder: ~/.shashwata-licensing  (never inside this repository)
# Writes  private.pem  (keep secret, back it up offline; anyone holding it can issue licences)
#         public.b64   (the base64 of the public key, to paste into Licensing.PUBLIC_KEY_BASE64 in apps/shared)
set -euo pipefail
dir="${1:-$HOME/.shashwata-licensing}"
case "$(cd "$(dirname "$dir")" 2>/dev/null && pwd)/$(basename "$dir")" in
  "$(cd "$(dirname "$0")/.." && pwd)"/*) echo "Refusing to write the private key inside the repository." >&2; exit 1;; esac
[ -e "$dir/private.pem" ] && { echo "$dir/private.pem already exists; not overwriting. Move it first if you really want a new key." >&2; exit 1; }
mkdir -p "$dir"; chmod 700 "$dir"
openssl genpkey -algorithm ed25519 -out "$dir/private.pem"; chmod 600 "$dir/private.pem"
openssl pkey -in "$dir/private.pem" -pubout -outform DER | base64 -w0 > "$dir/public.b64" 2>/dev/null || openssl pkey -in "$dir/private.pem" -pubout -outform DER | base64 | tr -d '\n' > "$dir/public.b64"
echo "Private key: $dir/private.pem  (secret)"; echo "Public key (base64): $(cat "$dir/public.b64")"
echo "Next: put the public key in apps/shared/src/main/kotlin/app/shashwata/shared/Licence.kt (PUBLIC_KEY_BASE64), rebuild, and ship."
