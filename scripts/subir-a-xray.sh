#!/usr/bin/env bash
# Carga la ejecución de Cucumber en Jira Xray Cloud y adjunta el PDF de evidencia.
# Variables (desde el almacén de credenciales de Jenkins o de GitHub, nunca en el repo):
#   XRAY_CLIENT_ID, XRAY_CLIENT_SECRET  API key de Xray Cloud
#   JIRA_BASIC                          base64 de «correo:token-de-api» de Jira
#   JIRA_SITIO                          por ejemplo mi-empresa.atlassian.net
# Requiere curl y jq. Los secretos van a curl por stdin, nunca como argumentos (se verían con ps).
set -euo pipefail
: "${XRAY_CLIENT_ID:?}" "${XRAY_CLIENT_SECRET:?}" "${JIRA_BASIC:?}" "${JIRA_SITIO:?}"

token=$(jq -n '{client_id: env.XRAY_CLIENT_ID, client_secret: env.XRAY_CLIENT_SECRET}' |
  curl -sSf https://xray.cloud.getxray.app/api/v2/authenticate -H 'Content-Type: application/json' -d @- | tr -d '"')

clave=$(printf 'Authorization: Bearer %s\n' "$token" |
  curl -sSf https://xray.cloud.getxray.app/api/v2/import/execution/cucumber/multipart \
    -H @- -F info=@info.json -F results=@results/cucumber.json | jq -er .key) # -e: sin clave (null) corta acá, no sigue a /issue/null
echo "Ejecución creada en Xray: ${clave}"

printf 'Authorization: Basic %s\n' "$JIRA_BASIC" |
  curl -sSf -X POST "https://${JIRA_SITIO}/rest/api/3/issue/${clave}/attachments" \
    -H 'X-Atlassian-Token: no-check' -H @- -F file=@results/ExtentPdf.pdf > /dev/null
echo "Evidencia PDF adjunta a ${clave}"
