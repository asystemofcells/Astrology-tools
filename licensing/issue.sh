#!/usr/bin/env bash
# Issues one licence file.
#   ./issue.sh <product: panchang|workbench|bundle> "<holder name>" [expires YYYY-MM-DD, empty = no expiry] [private.pem]
# Prints the licence JSON to stdout; the buyer saves it as a .json file and pastes or opens it in the app.
set -euo pipefail
product="$1"; holder="$2"; expires="${3:-}"; key="${4:-$HOME/.shashwata-licensing/private.pem}"
case "$product" in panchang|workbench|bundle) ;; *) echo "product must be panchang, workbench or bundle" >&2; exit 1;; esac
issued="$(date +%F)"
tmp="$(mktemp)"; trap 'rm -f "$tmp" "$tmp.sig"' EXIT
printf 'shashwata-licence-v1\n%s\n%s\n%s\n%s' "$product" "$holder" "$issued" "$expires" > "$tmp"
openssl pkeyutl -sign -inkey "$key" -rawin -in "$tmp" -out "$tmp.sig"
sig="$(base64 -w0 < "$tmp.sig" 2>/dev/null || base64 < "$tmp.sig" | tr -d '\n')"
python3 - "$product" "$holder" "$issued" "$expires" "$sig" <<'P'
import json, sys
p, h, i, e, s = sys.argv[1:6]
print(json.dumps({"v": 1, "product": p, "holder": h, "issued": i, "expires": e, "sig": s}, ensure_ascii=False, indent=2))
P
