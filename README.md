# Regresión de home banking: Cucumber, Selenium Grid y CI en contenedores

[![Pruebas](https://github.com/reyalejandro/regresion-banca-cucumber/actions/workflows/pruebas.yml/badge.svg)](https://github.com/reyalejandro/regresion-banca-cucumber/actions/workflows/pruebas.yml)

**Último reporte real de la regresión completa en verde, sin instalar nada:** <https://reyalejandro.github.io/regresion-banca-cucumber/> (resumen de la corrida, reporte de Extent en [`/report/`](https://reyalejandro.github.io/regresion-banca-cucumber/report/)).

Suite de regresión de un home banking (login, apertura de cuentas, transferencias y API REST) que corre entera en contenedores: el banco de demostración, un Selenium Grid y el ejecutor de pruebas se levantan con un comando, en tu máquina, en GitHub Actions o en Jenkins, y cada corrida deja un PDF con una captura por paso.

> **English summary.** Banking regression suite (Cucumber + Selenium 4 + REST Assured, Java 17) running fully in containers: ParaBank (pinned by digest), a Selenium Grid and a non-root test-runner image, orchestrated with Docker Compose. GitHub Actions runs it on every push to `main`, every pull request, weekly and on demand, publishing a PDF/HTML report with a screenshot per step; when the full regression (`@regression`) passes on `main`, a separate Pages workflow deploys the latest Extent report to GitHub Pages (https://reyalejandro.github.io/regresion-banca-cucumber/); a Jenkinsfile does the same with credentials from the Jenkins store and an optional Jira Xray Cloud import.

**Origen.** Empezó como un framework de regresión de Tsoft para un banco de Chile, contra su sitio real; los 9 commits del código original los hice yo desde una cuenta de GitHub anterior, que ya no existe. Después lo hice genérico (sin datos del cliente) y lo pasé a [ParaBank](https://github.com/parasoft/parabank), el banco de demostración de Parasoft, para que cualquiera pueda correrlo.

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
  R -- "@regression en verde en main" --> PA["Artefacto pagina-report"]
  PA -- "pages.yml" --> G["GitHub Pages<br/>/report/"]
  R -. "SUBIR_A_XRAY" .-> X["Jira Xray Cloud"]
```

## Cómo funciona, paso a paso

Para reconstruirlo desde cero, archivo por archivo, con los comandos y la salida esperada: [docs/paso-a-paso.md](docs/paso-a-paso.md).

1. **`docker compose up`** levanta tres servicios en una red interna: ParaBank (fijado por digest, porque no publica versiones con número), Selenium Grid con Chrome y el ejecutor.
2. **El ejecutor** ([`Dockerfile`](Dockerfile)) es Maven con JDK 17 y un usuario sin privilegios. Las dependencias se bajan en una capa propia, que queda en caché mientras no cambie el `pom.xml`.
3. **[`scripts/ejecutar.sh`](scripts/ejecutar.sh)** espera a que el banco responda y a que el Grid diga `"ready": true` (un 200 no alcanza: el Grid responde antes de tener navegador), inicializa la base del banco para probar con datos conocidos y convierte los tags de Jenkins (`@smoke,@api`) en la expresión de Cucumber (`@smoke or @api`). Si la expresión no coincide con ningún escenario (por ejemplo `@smok`), falla en lugar de terminar en verde con 0 pruebas.
4. **Cucumber** corre los escenarios en Gherkin ([`features/`](src/test/resources/features)):
   - interfaz con Page Object y esperas explícitas ([`pages/`](src/test/java/pages)): login válido e inválido, apertura de una caja de ahorro y transferencia entre cuentas (que además verifica por la API que el saldo de origen baje y el de destino suba en el importe transferido);
   - API con REST Assured ([`ApiSteps.java`](src/test/java/definitions/ApiSteps.java)): login y consulta de cuentas, y que una clave incorrecta dé un error 4xx con su mensaje, sin abrir navegador (`@api`).
5. **Evidencia:** un hook adjunta una captura después de cada paso de interfaz y Extent Reports arma el PDF y el HTML. Cucumber escribe además `cucumber.json` (para Xray) y `cucumber.xml` (JUnit, para Jenkins).
6. **CI** ([`.github/workflows/pruebas.yml`](.github/workflows/pruebas.yml)): en cada push a `main`, en cada PR, todos los lunes y a mano (con tags a elección); un cambio sólo en `site/` o en un `.md` no corre la suite. La corrida de los lunes prueba que el pipeline, con todo fijado por digest y versión, sigue reproduciendo en verde aunque no haya commits; un job `keepalive` reactiva el workflow en cada corrida para que GitHub no pause el cron a los 60 días sin actividad. Acciones fijadas por SHA, permisos de sólo lectura, resumen de resultados en la corrida y reporte como artefacto por 14 días. Antes de la suite prueba `subir-a-xray.sh` con un `curl` falso ([`ci/prueba-subir-a-xray.sh`](ci/prueba-subir-a-xray.sh)); después comprueba que exista `results/ExtentPdf.pdf` y que `TAGS=@no-existe` falle. Si la regresión completa (`@regression`) pasa en `main`, guarda además el reporte de Extent con un `summary.json` de cada escenario como artefacto `pagina-report` (90 días), con sus JS y CSS de CDN fijados por SHA y SRI. Las corridas parciales y las de PR no lo guardan.
7. **Página** ([`.github/workflows/pages.yml`](.github/workflows/pages.yml)): corre cuando `Pruebas` termina bien en `main`, cuando cambia `site/**` (aunque la suite esté en rojo) y a mano. Busca con `gh` la última corrida de push, lunes o manual (nunca de una PR, aunque venga de un fork con rama `main`) que tenga `pagina-report`, lo pone en `/report/` junto a [`site/index.html`](site/index.html) y lo publica con un job que es el único con `pages: write` e `id-token: write`. La página lleva también `report.tar.gz`: si el artefacto ya venció, se reusa el reporte publicado.
8. **Jenkins** ([`Jenkinsfile`](Jenkinsfile)), un pipeline aparte del de GitHub Actions: parámetro `TAGS`, credenciales con `withCredentials` desde el almacén de Jenkins, reporte JUnit y artefactos archivados, entorno siempre bajado al final y carga opcional a Xray Cloud, también cuando hay pruebas en rojo (`catchError` marca el build como fallido sin saltear la carga) ([`scripts/subir-a-xray.sh`](scripts/subir-a-xray.sh), necesita `jq` en el agente; copia el reporte del contenedor antes de subirlo y pasa los secretos a `curl` por stdin, no como argumentos; si Xray no devuelve la clave de la ejecución, corta antes de llamar a Jira).

## Inicio rápido

Sólo hace falta Docker (con Compose v2). Después de clonar, un comando levanta todo y corre la suite:

```bash
docker compose up --build --abort-on-container-exit --exit-code-from pruebas
```

Entra con `john`/`demo`, el usuario público que trae ParaBank; para otro, definir `BANCO_USUARIO` y `BANCO_CLAVE`. Para ver el reporte y limpiar:

```bash
docker compose cp pruebas:/home/qa/app/results/. ./results   # results/ExtentPdf.pdf y results/test-output/Index.html
docker compose down -v
```

Sólo un subconjunto: `TAGS=@smoke` o `TAGS=@api,@smoke` delante del comando. Sin Docker, el último reporte real está en la [página del proyecto](https://reyalejandro.github.io/regresion-banca-cucumber/).

## Qué hace cada archivo

| Archivo | Qué hace |
|---|---|
| [`docker-compose.yml`](docker-compose.yml) | Define los tres contenedores (banco, Grid y ejecutor), la red interna y las variables |
| [`Dockerfile`](Dockerfile) | Imagen del ejecutor: Maven + JDK 17, usuario sin privilegios, dependencias en caché |
| [`scripts/ejecutar.sh`](scripts/ejecutar.sh) | Espera al banco y al Grid, reinicia los datos, traduce los tags y corre `mvn test` |
| [`pom.xml`](pom.xml) | Dependencias con versión fija (Cucumber, Selenium, REST Assured, Extent) y plugins de Maven |
| [`src/test/resources/features/`](src/test/resources/features) | Los escenarios en Gherkin, con sus tags |
| [`src/test/java/definitions/`](src/test/java/definitions) | Los pasos (`BancoSteps`, `ApiSteps`, `BackgroundBanco`) y los hooks que abren el navegador y sacan capturas |
| [`src/test/java/pages/`](src/test/java/pages) | Page Objects: localizadores y acciones de cada pantalla |
| [`src/test/java/baseConfig/`](src/test/java/baseConfig), [`constans/`](src/test/java/constans) | Creación del navegador (Grid o local) y configuración por variables de entorno |
| [`src/test/java/runners/RunCucumberTest.java`](src/test/java/runners/RunCucumberTest.java) | Une Cucumber con JUnit y define las salidas (JSON, JUnit, Extent) |
| [`src/test/resources/extent*`](src/test/resources) | Dónde y cómo Extent escribe el HTML, el PDF y las capturas |
| [`.github/workflows/pruebas.yml`](.github/workflows/pruebas.yml), [`pages.yml`](.github/workflows/pages.yml) | CI: corre la suite y publica la página |
| [`Jenkinsfile`](Jenkinsfile), [`scripts/subir-a-xray.sh`](scripts/subir-a-xray.sh), [`info.json`](info.json) | El mismo flujo en Jenkins y la carga opcional a Jira Xray (`info.json` son los datos de la Test Execution) |
| [`ci/prueba-subir-a-xray.sh`](ci/prueba-subir-a-xray.sh) | Prueba la carga a Xray con un `curl` falso, sin cuenta de Jira |
| [`site/index.html`](site/index.html) | La página de GitHub Pages, que muestra el último reporte real |

## Herramientas y metodologías

| Herramienta | Qué es | Qué hace en este proyecto | Para qué sirve |
|---|---|---|---|
| Java 17 | Lenguaje y plataforma | Código de pasos, páginas y configuración | Ecosistema estándar de automatización en bancos |
| Maven (+ compiler y Surefire) | Herramienta de build | Baja dependencias (`dependency:go-offline`), compila y corre `mvn test` | Builds reproducibles con versiones fijas |
| Cucumber 7.2 + Gherkin | Framework de BDD y su lenguaje Given/When/Then | Corre las features y filtra por tags (`@smoke`, `@api`, `@regression`) | Que negocio y QA lean la misma especificación que se ejecuta |
| JUnit 4 (cucumber-junit) | Ejecutor de pruebas | `RunCucumberTest` engancha Cucumber con Surefire | Integración estándar con Maven y reportes JUnit |
| PicoContainer | Inyección de dependencias liviana | La usa Cucumber para instanciar las clases de pasos | Pasos sin estado global compartido a mano |
| Selenium 4.33 (WebDriver) | Automatización de navegador | Maneja Chrome desde los Page Objects con esperas explícitas | Probar la interfaz como la usa el cliente |
| Selenium Grid (`selenium/standalone-chrome`) | Servidor de navegadores remotos | Chrome headless en su propio contenedor, vía `RemoteWebDriver` | El ejecutor no necesita navegador; escalar es sumar nodos |
| Selenium Manager | Gestor de drivers incluido en Selenium | Baja Chrome y chromedriver si se corre sin Grid | Correr local sin instalar drivers a mano |
| REST Assured 5 + Hamcrest | DSL para probar APIs HTTP y sus comparadores | Login y consulta de cuentas contra la API de ParaBank | Validar las reglas debajo de la interfaz, rápido |
| Extent Reports (adaptador Cucumber 7) | Librería de reportes | HTML (Spark) y PDF con una captura por paso | Evidencia auditable de cada corrida |
| ParaBank | Banco de demostración de Parasoft | Sistema bajo prueba, imagen fijada por digest | Flujos bancarios reales que cualquiera puede correr |
| Docker | Contenedores | Imagen del ejecutor (Maven + JDK 17, usuario no root) | El mismo entorno en cualquier máquina |
| Docker Compose | Orquestador de varios contenedores | Levanta banco, Grid y ejecutor en una red interna con un comando | Entorno de prueba descartable |
| Bash + curl | Shell y cliente HTTP | Esperas de disponibilidad, reinicio de la base, traducción de tags, carga a Xray | Pegamento sin pausas fijas |
| jq | Procesador de JSON por línea de comandos | Arma el pedido de autenticación y lee la clave que devuelve Xray | JSON seguro en scripts |
| Python 3 | Lenguaje de scripting | Resume `cucumber.xml` en la corrida y `cucumber.json` en `summary.json` para la página | Resultados legibles sin bajar artefactos |
| GitHub Actions | Servicio de CI/CD | `pruebas.yml` corre la suite en push, PR, cada lunes y a mano; `pages.yml` publica la página | Cada cambio se prueba solo |
| GitHub CLI (`gh`) | Cliente de GitHub por línea de comandos | En `pages.yml`, busca la última regresión completa en verde y baja su artefacto | Publicar la página sin volver a correr la suite |
| GitHub Pages | Hosting estático | Sirve la página y el último reporte de la regresión completa en verde | Evidencia pública y siempre actualizada |
| Jenkins | Servidor de CI | `Jenkinsfile` con parámetro `TAGS`, `withCredentials`, JUnit y artefactos | El mismo flujo para equipos que usan Jenkins |
| Jira Xray Cloud + API de Jira | Gestión de pruebas en Jira | Importa `cucumber.json` como Test Execution y adjunta el PDF (opcional) | Trazabilidad de requisito a ejecución |

| Metodología o práctica | Cómo se aplica acá |
|---|---|
| BDD (desarrollo guiado por comportamiento) | Features en Gherkin con las claves de Jira como tags (`@TEST_BANCO-2`) para que Xray vincule cada escenario |
| Page Object Model | `LoginPage` y `CuentasPage` guardan localizadores y acciones; los pasos sólo expresan la intención |
| Pirámide de pruebas | Pruebas de API con REST Assured junto a pocos flujos de punta a punta por interfaz |
| Integración y pruebas continuas | La suite corre en cada push y PR, y todos los lunes para probar que el pipeline fijado sigue siendo reproducible |
| Infraestructura como código | El entorno de prueba vive en `docker-compose.yml`, `Dockerfile`, el workflow y el `Jenkinsfile` |
| Entornos efímeros | Cada corrida crea y destruye todo (`down -v`) y reinicia los datos del banco |
| DevSecOps y mínimo privilegio | Ejecutor no root, acciones fijadas por SHA, token de sólo lectura, permisos de Pages sólo en el job de deploy, credenciales sólo desde almacenes de secretos |
| Reproducibilidad | ParaBank, el Grid y la imagen base del ejecutor fijados por digest; dependencias por versión |
| Evidencia por paso | Captura en cada paso de interfaz, PDF para auditoría, JUnit y JSON para CI y Jira |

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
- **La página en su propio workflow:** un cambio en `site/` se publica aunque la suite esté en rojo, y la Home nunca muestra una corrida parcial (otros tags) porque sólo la regresión completa en `main` guarda el reporte para la página.
- **Cucumber 7.2 y el adaptador de Extent del código original se mantienen;** Selenium sí se actualizó a 4.33 (Java 17). El adaptador trae un Lombok viejo que rompe con Java 17, así que el compilador corre sin procesadores de anotaciones (`<proc>none</proc>`).

## Qué salió mal y cómo lo resolví

- **La compilación falló en CI** con un `IllegalAccessError` de Lombok: venía como dependencia transitiva del adaptador de reportes. Se resolvió desactivando los procesadores de anotaciones, que el código no usa.
- **El reporte de Extent no servía tal cual en GitHub Pages:** se llama `Index.html` (Pages distingue mayúsculas) y apunta las capturas con `../test-output/screenshots/`, que fuera de su carpeta no existe. El workflow lo renombra a `index.html` y corrige esas rutas al armar la página.
- **La primera versión publicaba desde el mismo workflow de pruebas:** una corrida manual con `@api` en `main` reemplazaba el reporte completo por uno parcial, y un cambio en la página no salía mientras la suite estuviera en rojo. Se separó en `pages.yml` y sólo la regresión completa guarda el reporte.
- **La prueba de API fallaba y la de interfaz no,** con el mismo usuario: la API corría primero y la base del banco todavía no tenía sus datos. Ahora el ejecutor llama a `initializeDB` antes de la suite.
- **Un filtro de tags mal escrito (`@smok`) terminaba en verde con 0 pruebas.** Primero se agregó el control en `ejecutar.sh`; después se vio que con 0 escenarios el adaptador de Extent puede cortar antes de que se escriba `cucumber.xml`, así que ahora se exige al menos un escenario en el JUnit, y el CI comprueba que `@no-existe` falle.
- **La carga a Xray desde Jenkins no encontraba el reporte,** que quedaba dentro del contenedor, y pasaba los secretos como argumentos de `curl`, visibles con `ps`. Ahora copia el reporte antes y manda los secretos por stdin.
- **`docker compose cp` y `docker compose down` exigían las variables del usuario.** Se les dio el valor por defecto `john`/`demo` en `docker-compose.yml`.

## Qué mejoraría

- Correr los escenarios en paralelo con varios nodos del Grid.
- Guardar un historial de corridas en la página (hoy muestra sólo la última en verde).
- Actualizar Cucumber y el adaptador de Extent juntos y sacar la excepción de Lombok. El reporte de Extent de esta versión no es responsive: a 390 px sólo se lee el dashboard y la tabla de tags desborda; en el teléfono, el resumen legible es la tabla de la página.
