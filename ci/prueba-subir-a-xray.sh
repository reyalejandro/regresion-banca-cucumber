#!/usr/bin/env bash
# Prueba scripts/subir-a-xray.sh sin cuenta de Jira: un curl falso responde como Xray y anota cada llamada.
# 1) Xray devuelve la clave PROJ-7: el PDF tiene que ir a /issue/PROJ-7/attachments, ningún secreto puede ir como argumento
#    y las cabeceras Authorization tienen que llegar por stdin (-H @-).
# 2) Xray devuelve un error sin clave: el script tiene que cortar sin llamar a Jira (antes seguía con /issue/null).
set -euo pipefail
raiz=$(cd "$(dirname "$0")/.." && pwd)
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
mkdir -p "$tmp/bin" "$tmp/results"
cat > "$tmp/bin/curl" <<'FALSO'
#!/usr/bin/env bash
case " $* " in *" @- "*) cat >> "$CURL_LOG.stdin" ;; esac # como el curl real, sólo lee stdin con -H @- o -d @-
echo "$*" >> "$CURL_LOG"
case "$*" in
  *authenticate*) echo '"token-falso"' ;;
  *import*) cat "$RESPUESTA_IMPORT" ;;
esac
FALSO
chmod +x "$tmp/bin/curl"
cd "$tmp"
echo '{}' > info.json; echo '[]' > results/cucumber.json; echo '%PDF-' > results/ExtentPdf.pdf
export XRAY_CLIENT_ID=id-falso XRAY_CLIENT_SECRET=secreto-falso JIRA_BASIC=basic-falso JIRA_SITIO=ejemplo.atlassian.net

echo '{"id":"10500","key":"PROJ-7"}' > import.json
CURL_LOG=$tmp/log1 RESPUESTA_IMPORT=$tmp/import.json PATH="$tmp/bin:$PATH" bash "$raiz/scripts/subir-a-xray.sh" < /dev/null
grep -q 'ejemplo.atlassian.net/rest/api/3/issue/PROJ-7/attachments' "$tmp/log1" || { echo "FALLA: el PDF no fue a PROJ-7"; cat "$tmp/log1"; exit 1; }
! grep -qE 'secreto-falso|basic-falso|token-falso' "$tmp/log1" || { echo "FALLA: un secreto fue como argumento de curl"; exit 1; }
grep -q 'Authorization: Bearer token-falso' "$tmp/log1.stdin" || { echo "FALLA: el token de Xray no llegó por stdin"; exit 1; }
grep -q 'Authorization: Basic basic-falso' "$tmp/log1.stdin" || { echo "FALLA: la credencial de Jira no llegó por stdin"; exit 1; }

echo '{"error":"Error retrieving Project from Jira"}' > import.json
if CURL_LOG=$tmp/log2 RESPUESTA_IMPORT=$tmp/import.json PATH="$tmp/bin:$PATH" bash "$raiz/scripts/subir-a-xray.sh" < /dev/null; then
  echo "FALLA: siguió sin clave de issue"; cat "$tmp/log2"; exit 1
fi
! grep -q attachments "$tmp/log2" || { echo "FALLA: llamó a Jira sin clave"; cat "$tmp/log2"; exit 1; }
echo "subir-a-xray.sh: OK"
