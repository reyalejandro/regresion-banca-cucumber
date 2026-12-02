#!/usr/bin/env bash
# Espera a que el banco y el Selenium Grid respondan y corre la suite con los tags pedidos.
# TAGS acepta una lista separada por comas («@smoke,@api»), como el parámetro de Jenkins, y la
# convierte en la expresión de Cucumber («@smoke or @api»).
set -euo pipefail

esperar() {
  local nombre=$1 url=$2
  for i in $(seq 1 60); do
    if curl -fsS -o /dev/null "$url"; then echo "$nombre listo"; return 0; fi
    sleep 2
  done
  echo "$nombre no respondió en 120 s: $url" >&2
  exit 1
}

esperar "Banco" "${BANCO_URL}/index.htm"
if [ -n "${SELENIUM_REMOTE_URL:-}" ]; then
  # El Grid responde 200 antes de tener un navegador disponible: se espera a "ready": true
  for i in $(seq 1 60); do
    curl -fsS "${SELENIUM_REMOTE_URL%/}/status" 2>/dev/null | grep -q '"ready": *true' && { echo "Selenium Grid listo"; break; }
    [ "$i" = 60 ] && { echo "El Selenium Grid no quedó listo en 120 s" >&2; exit 1; }
    sleep 2
  done
fi

# Datos conocidos antes de probar: ParaBank recarga sus clientes y cuentas de demostración
curl -fsS -X POST -o /dev/null "${BANCO_URL}/services/bank/initializeDB"
echo "Base del banco inicializada" # sin &&: con set -e, un curl a la izquierda de && no corta el script

TAGS="${TAGS:-@regression}"
EXPRESION="${TAGS//,/ or }"
echo "Ejecutando: ${EXPRESION}"

mvn -B test -Dcucumber.filter.tags="${EXPRESION}"

# Cucumber termina en verde si la expresión no coincide con ningún escenario (por ejemplo @smok): eso es un error.
# Se exige al menos un escenario en el JUnit (con 0, el adaptador de Extent puede cortar antes de que se escriba).
if ! grep -Eqs '<testsuite[^>]* tests="[1-9]' results/cucumber.xml; then
  echo "No hay escenarios con los tags ${EXPRESION}" >&2
  exit 1
fi
