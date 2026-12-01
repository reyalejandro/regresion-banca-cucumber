#!/usr/bin/env bash
# Carga la ejecución de Cucumber en Jira Xray Cloud y adjunta el PDF de evidencia.
# Variables (desde el almacén de credenciales de Jenkins o de GitHub, nunca en el repo):
#   XRAY_CLIENT_ID, XRAY_CLIENT_SECRET  API key de Xray Cloud
#   JIRA_BASIC                          base64 de «correo:token-de-api» de Jira
#   JIRA_SITIO                          por ejemplo mi-empresa.atlassian.net
set -euo pipefail
: "${XRAY_CLIENT_ID:?}" "${XRAY_CLIENT_SECRET:?}" "${JIRA_BASIC:?}" "${JIRA_SITIO:?}"

token=$(curl -sSf https://xray.cloud.getxray.app/api/v2/authenticate \
  -H 'Content-Type: application/json' \
  -d "$(jq -n --arg id "$XRAY_CLIENT_ID" --arg s "$XRAY_CLIENT_SECRET" '{client_id: $id, client_secret: $s}')" | tr -d '"')

clave=$(curl -sSf https://xray.cloud.getxray.app/api/v2/import/execution/cucumber/multipart \
  -H "Authorization: Bearer ${token}" \
  -F info=@info.json -F results=@results/cucumber.json | jq -r .key)
echo "Ejecución creada en Xray: ${clave}"

curl -sSf -X POST "https://${JIRA_SITIO}/rest/api/3/issue/${clave}/attachments" \
  -H 'X-Atlassian-Token: no-check' -H "Authorization: Basic ${JIRA_BASIC}" \
  -F file=@results/ExtentPdf.pdf > /dev/null
echo "Evidencia PDF adjunta a ${clave}"
