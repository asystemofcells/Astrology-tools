#!/usr/bin/env bash
# Sets the repository secrets used by .github/workflows/build.yml, from your own terminal.
#   gh auth login      (once)
#   scripts/set-secrets.sh [owner/repo]
# Each prompt can be skipped with Enter. Nothing is echoed, logged or written to disk by this script. No secret is needed for the
# unsigned builds; the workflow signs only the platforms whose secrets exist.
set -euo pipefail
repo="${1:-$(gh repo view --json nameWithOwner -q .nameWithOwner)}"
echo "Setting secrets on $repo"
ask() { # name  prompt
  local v; read -r -s -p "$2 (Enter to skip): " v; echo
  [ -n "$v" ] && printf '%s' "$v" | gh secret set "$1" --repo "$repo" && echo "  set $1" || echo "  skipped $1"
}
file() { # name  prompt  (reads a file, base64)
  local p; read -r -p "$2 path (Enter to skip): " p
  if [ -n "$p" ]; then [ -f "$p" ] || { echo "  no such file"; return; }; base64 < "$p" | tr -d '\n' | gh secret set "$1" --repo "$repo" && echo "  set $1"; else echo "  skipped $1"; fi
}
echo; echo "== macOS (needs Apple Developer Program: Developer ID Application certificate exported as .p12) =="
file MACOS_CERTIFICATE "Certificate .p12"; ask MACOS_CERTIFICATE_PASSWORD ".p12 password"
ask MACOS_SIGN_IDENTITY 'Identity, e.g. Developer ID Application: Name (TEAMID)'
ask APPLE_ID "Apple ID email (for notarisation)"; ask APPLE_TEAM_ID "Apple Team ID"; ask APPLE_APP_PASSWORD "App-specific password"
echo; echo "== Windows (code-signing certificate as .pfx) =="
file WIN_CERT_PFX_BASE64 "Certificate .pfx"; ask WIN_CERT_PASSWORD ".pfx password"
echo; gh secret list --repo "$repo"
