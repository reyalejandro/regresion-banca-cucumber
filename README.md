# Regresión de home banking: Cucumber, Selenium Grid y CI en contenedores

[![Pruebas](https://github.com/reyalejandro/regresion-banca-cucumber/actions/workflows/pruebas.yml/badge.svg)](https://github.com/reyalejandro/regresion-banca-cucumber/actions/workflows/pruebas.yml)

Suite de regresión de un home banking (login, apertura de cuentas, transferencias y API REST) que corre entera en contenedores: el banco de demostración, un Selenium Grid y el ejecutor de pruebas se levantan con un comando, en tu máquina, en GitHub Actions o en Jenkins, y cada corrida deja un PDF con una captura por paso.

> **English summary.** Banking regression suite (Cucumber + Selenium 4 + REST Assured, Java 17) running fully in containers: ParaBank (pinned by digest), a Selenium Grid and a non-root test-runner image, orchestrated with Docker Compose. GitHub Actions runs it on every push and weekly, publishing a PDF/HTML report with a screenshot per step; a Jenkinsfile does the same with credentials from the Jenkins store and an optional Jira Xray Cloud import.

**Origen.** Empezó en 2022 como el framework de regresión que armé en Tsoft para un banco de Chile, contra su sitio real. En 2026 lo hice genérico (sin datos del cliente, también en el historial) y lo pasé a [ParaBank](https://github.com/parasoft/parabank), el banco de demostración de Parasoft, para que cualquiera pueda correrlo.

## Arquitectura

```mermaid
flowchart LR
  subgraph CI["GitHub Actions o Jenkins"]
    T["TAGS: @smoke,@api"]
  end
  subgraph Compose["docker compose (red interna, sin puertos al host)"]
    P["pruebas<br/>Maven + JDK 17<br/>usuario no root"]
    S["selenium<br/>Chrome en Grid"]
    B["parabank<br/>fijado por digest"]
  end
  T --> P
  P -- "WebDriver remoto" --> S
  S -- "navega" --> B
  P -- "REST Assured" --> B
  P --> R["results/<br/>PDF, HTML, JSON, JUnit"]
  R --> A["Artefacto de la corrida"]
  R -. "SUBIR_A_XRAY" .-> X["Jira Xray Cloud"]
```

## Cómo funciona, paso a paso

1. **`docker compose up`** levanta tres servicios en una red interna: ParaBank (fijado por digest, porque no publica versiones con número), Selenium Grid con Chrome y el ejecutor.
2. **El ejecutor** ([`Dockerfile`](Dockerfile)) es Maven con JDK 17 y un usuario sin privilegios. Las dependencias se bajan en una capa propia, que queda en caché mientras no cambie el `pom.xml`.
3. **[`scripts/ejecutar.sh`](scripts/ejecutar.sh)** espera a que el banco responda y a que el Grid diga `"ready": true` (un 200 no alcanza: el Grid responde antes de tener navegador), inicializa la base del banco para probar con datos conocidos y convierte los tags de Jenkins (`@smoke,@api`) en la expresión de Cucumber (`@smoke or @api`).
4. **Cucumber** corre los escenarios en Gherkin ([`features/`](src/test/resources/features)):
   - interfaz con Page Object y esperas explícitas ([`pages/`](src/test/java/pages)): login válido e inválido, apertura de una caja de ahorro y transferencia entre cuentas;
   - API con REST Assured ([`ApiSteps.java`](src/test/java/definitions/ApiSteps.java)): login y consulta de cuentas, sin abrir navegador (`@api`).
5. **Evidencia:** un hook adjunta una captura después de cada paso de interfaz y Extent Reports arma el PDF y el HTML. Cucumber escribe además `cucumber.json` (para Xray) y `cucumber.xml` (JUnit, para Jenkins).
6. **CI** ([`.github/workflows/pruebas.yml`](.github/workflows/pruebas.yml)): en cada push, en cada PR y todos los lunes. Acciones fijadas por SHA, permisos de sólo lectura, resumen de resultados en la corrida y reporte como artefacto por 14 días.
7. **Jenkins** ([`Jenkinsfile`](Jenkinsfile)): parámetro `TAGS`, credenciales con `withCredentials` desde el almacén de Jenkins, reporte JUnit y artefactos archivados, entorno siempre bajado al final y carga opcional a Xray Cloud ([`scripts/subir-a-xray.sh`](scripts/subir-a-xray.sh)).

## Correrlo

```bash
# Usuario de demostración que trae ParaBank
BANCO_USUARIO=john BANCO_CLAVE=demo docker compose up --build --abort-on-container-exit --exit-code-from pruebas
docker compose cp pruebas:/home/qa/app/results ./results   # PDF en results/ExtentPdf.pdf
docker compose down -v
```

Sólo un subconjunto: `TAGS=@smoke` o `TAGS=@api,@smoke`.

## Qué demuestra

| DevOps | Calidad |
|---|---|
| Entorno de prueba descartable y reproducible con Docker Compose | BDD con Gherkin y Cucumber |
| Imagen del ejecutor no root, con capas cacheadas | Page Object y esperas explícitas, sin pausas fijas |
| Dependencia externa fijada por digest | Pruebas de interfaz y de API en la misma suite |
| Esperas de disponibilidad reales antes de probar | Datos conocidos: la base se inicializa en cada corrida |
| CI con acciones fijadas por SHA, mínimo privilegio y corrida semanal | Evidencia por paso para auditoría |
| Credenciales siempre por variables o almacén de secretos | Integración con Jira Xray Cloud por API |

## Decisiones

- **ParaBank en Docker en lugar de un sitio público:** la suite no depende de que un tercero esté arriba, y el CI prueba siempre la misma versión.
- **Selenium Grid en un contenedor aparte:** el ejecutor no necesita navegador, y escalar es sumar nodos al Grid.
- **Cucumber 7.2 y el adaptador de Extent de 2022 se mantienen;** Selenium sí se actualizó a 4.33 (Java 17). El adaptador trae un Lombok viejo que rompe con Java 17, así que el compilador corre sin procesadores de anotaciones (`<proc>none</proc>`).

## Qué salió mal y cómo lo resolví

- **La compilación falló en CI** con un `IllegalAccessError` de Lombok: venía como dependencia transitiva del adaptador de reportes. Se resolvió desactivando los procesadores de anotaciones, que el código no usa.
- **La prueba de API fallaba y la de interfaz no,** con el mismo usuario: la API corría primero y la base del banco todavía no tenía sus datos. Ahora el ejecutor llama a `initializeDB` antes de la suite.

## Qué mejoraría

- Correr los escenarios en paralelo con varios nodos del Grid.
- Publicar el reporte HTML en GitHub Pages en cada corrida de `main`.
- Actualizar Cucumber y el adaptador de Extent juntos y sacar la excepción de Lombok.
