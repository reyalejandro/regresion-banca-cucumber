# Paso a paso: cómo se arma este proyecto de 0 a 100

Guía para reconstruir el proyecto desde una carpeta vacía, en el orden en que conviene crear cada archivo. Cada paso dice qué se crea, por qué, qué comando correr y qué salida esperar. Las salidas son las que deja el CI real del repo.

## Qué es original y qué se agregó después

El proyecto empezó en 2022 como un framework de regresión de Tsoft para un banco de Chile, contra su sitio real. Más tarde se hizo genérico, se pasó a ParaBank y se sumó todo lo de contenedores y CI.

| Parte | Original (2022, Tsoft) | Agregado después |
|---|---|---|
| Maven + Cucumber 7.2.3 + JUnit 4 + PicoContainer | Sí, con Java 8 | Java 17 y `<proc>none</proc>` |
| Selenium | 4.1.3 con WebDriverManager, contra el sitio del banco | 4.33, Selenium Grid en contenedor o Chrome local con Selenium Manager |
| Page Object, hooks con captura por paso, Extent (HTML y PDF) | Sí | Page Objects nuevos para ParaBank (`LoginPage`, `CuentasPage`) |
| Tags `@regression` y claves de Jira para Xray, `info.json` | Sí | Tags `@smoke` y `@api`, claves `@TEST_BANCO-n` |
| REST Assured 5.0.1 | Sí, en utilidades propias | Pruebas de API contra ParaBank (`ApiSteps`, tag `@api`) |
| Utilidades propias del cliente (bases de datos, correo) | Sí | Quitadas |
| `Dockerfile`, `docker-compose.yml`, `scripts/`, GitHub Actions, GitHub Pages, `Jenkinsfile` | No | Sí |

## Requisitos

| Qué instalar | Para qué | Obligatorio |
|---|---|---|
| Git | Clonar y versionar | Sí |
| Docker con Compose v2 (`docker compose`) | Levanta el banco, el Grid y el ejecutor. Maven, el JDK 17 y Chrome vienen dentro de las imágenes | Sí |
| Cuenta de GitHub | Actions para el CI y Pages para la página | Para los pasos 12 y 13 |
| Jenkins con Docker en el agente, y `jq` | El mismo flujo en Jenkins y la carga a Xray | Sólo para el paso 14 |
| Jira con Xray Cloud | Registrar cada ejecución como Test Execution | Sólo para el paso 14 |

No hace falta instalar Java, Maven ni Chrome: todo corre en contenedores.

## Los pasos

### 1. El proyecto Maven: `pom.xml`

Se crea primero porque define con qué se compila y qué librerías hay. Dependencias, todas con versión fija y `scope` `test`: `selenium-java` 4.33.0, `cucumber-java`, `cucumber-junit` y `cucumber-picocontainer` 7.2.3, `extentreports-cucumber7-adapter` 1.3.2 y `rest-assured` 5.0.1. Propiedades: UTF-8 y `maven.compiler.release` 17. Plugins: `maven-compiler-plugin` 3.13.0 con `<proc>none</proc>` (ver «Errores en el camino») y `maven-surefire-plugin` 3.2.5.

Todavía no hay nada que correr: la descarga de dependencias se comprueba en el paso 9.

### 2. Los escenarios: `src/test/resources/features/`

Se escriben antes que el código porque son la especificación: Gherkin, con los pasos en español y las palabras clave en inglés (`Given`, `When`, `Then`).

- `banco/Login.feature`: ingreso válido y con clave incorrecta.
- `banco/Cuentas.feature`: apertura de una caja de ahorro y transferencia entre cuentas propias.
- `api/Api.feature`: consulta de cuentas por la API y clave incorrecta. La feature lleva `@api`, que más adelante indica que no se abre navegador.

Cada escenario lleva `@regression`; los más importantes, también `@smoke`; y la clave de su prueba en Jira (`@TEST_BANCO-2`), para que Xray vincule el resultado. Son 6 escenarios, 3 con `@smoke`.

### 3. La configuración: `src/test/java/constans/Constant.java`

Lee todo de variables de entorno (o propiedades de sistema), así no hay URLs ni claves en el código: `BANCO_URL` (por defecto `http://localhost:8080/parabank`), `SELENIUM_REMOTE_URL` (vacía por defecto), y `BANCO_USUARIO` y `BANCO_CLAVE`, que son obligatorias: si faltan, falla con «Falta la variable …».

### 4. El navegador: `src/test/java/baseConfig/`

- `DriverManager.java` crea Chrome headless. Si existe `SELENIUM_REMOTE_URL`, usa un `RemoteWebDriver` contra el Grid; si no, un `ChromeDriver` local que Selenium Manager baja solo.
- `DriverContext.java` lo expone de forma estática para los Page Objects y los hooks.

### 5. Las pantallas: `src/test/java/pages/`

Page Object: `LoginPage` (usuario, clave, resumen de cuentas y mensaje de error) y `CuentasPage` (abrir cuenta y transferir). Cada clase guarda sus localizadores (`By.id`, `By.cssSelector`) y espera con `WebDriverWait` de 15 s a que cada elemento esté listo, sin pausas fijas.

### 6. Los pasos y los hooks: `src/test/java/definitions/`

- `BackgroundBanco.java`: comprueba que el navegador abrió el sitio del banco.
- `BancoSteps.java`: los pasos de interfaz, que usan los Page Objects. Recibe `ApiSteps` por constructor (PicoContainer lo inyecta) para verificar por la API que la transferencia movió los saldos.
- `ApiSteps.java`: REST Assured contra `/services/bank`: login, cuentas con número y saldo, y que una clave incorrecta dé un 4xx con «Invalid username and/or password».
- `Hooks.java`: abre el navegador antes de cada escenario que no sea `@api`, lo cierra al final y adjunta una captura después de cada paso.

### 7. El runner y los reportes

- `src/test/java/runners/RunCucumberTest.java`: une Cucumber con JUnit para que Surefire lo corra con `mvn test`. Salidas: consola (`pretty`), Extent, `results/cucumber.json` (para Xray) y `results/cucumber.xml` (JUnit, para Jenkins y el resumen del CI). No fija tags: se eligen con `-Dcucumber.filter.tags`.
- `src/test/resources/extent.properties`: activa el HTML (Spark) en `results/test-output/` y el PDF en `results/ExtentPdf.pdf`, con las capturas en `results/test-output/screenshots/`.
- `src/test/resources/extent-config.xml` y `pdf-config.yaml`: aspecto del HTML y del PDF (título, colores).

### 8. El script que corre la suite: `scripts/ejecutar.sh`

En orden:

1. Espera hasta 120 s a que el banco responda en `index.htm`.
2. Espera a que el Grid diga `"ready": true` en `/status`, porque responde 200 antes de tener un navegador.
3. Llama a `initializeDB` para que el banco tenga sus datos de demostración.
4. Convierte `TAGS=@smoke,@api` en la expresión `@smoke or @api` y corre `mvn -B test -Dcucumber.filter.tags=...`.
5. Exige al menos un escenario en `results/cucumber.xml`; si no hay ninguno, falla con «No hay escenarios con los tags …».

Junto con él, `.gitattributes` fuerza fin de línea LF en `*.sh`, `Dockerfile`, `*.yml` y `Jenkinsfile`, para que un clon en Windows no los pase a CRLF, que bash no entiende. `.gitignore` deja afuera `target/`, `results/`, `.env` y los archivos del IDE.

### 9. La imagen del ejecutor: `Dockerfile`

Parte de `maven:3.9-eclipse-temurin-17`, fijada por digest. Instala `curl` si falta, crea el usuario `qa` sin privilegios, copia primero el `pom.xml` y corre `mvn -B -q dependency:go-offline` (esa capa queda en caché mientras no cambie el pom), después copia `src` y `scripts`, y arranca con `bash scripts/ejecutar.sh`.

Comprobación (ya con el `docker-compose.yml` del paso 10; con `docker build -t pruebas .` también sirve):

```bash
docker compose build pruebas
```

Tiene que terminar sin errores: ahí se bajan todas las dependencias del `pom.xml`.

### 10. El entorno completo: `docker-compose.yml`

Tres servicios en una red interna, sin puertos publicados en el host:

- `parabank`: el banco de demostración, fijado por digest porque no publica versiones con número.
- `selenium`: `selenium/standalone-chrome` fijado por digest, con `shm_size: 2gb` (Chrome necesita memoria compartida) y hasta 2 sesiones.
- `pruebas`: se construye con el `Dockerfile` y recibe `BANCO_URL=http://parabank:8080/parabank`, `SELENIUM_REMOTE_URL=http://selenium:4444`, `TAGS` (por defecto `@regression`) y el usuario: si no se definen `BANCO_USUARIO` y `BANCO_CLAVE`, usa `john`/`demo`, el usuario público de ParaBank.

### 11. Probarlo

```bash
docker compose up --build --abort-on-container-exit --exit-code-from pruebas
```

Salida esperada del contenedor `pruebas` (además de los pasos de cada escenario):

```text
Banco listo
Selenium Grid listo
Base del banco inicializada
Ejecutando: @regression
...
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
pruebas-1 exited with code 0
```

Más pruebas:

- Sólo una parte: `TAGS=@smoke docker compose up --build --abort-on-container-exit --exit-code-from pruebas` corre 3 escenarios.
- Un filtro mal escrito tiene que fallar: `docker compose run --rm -e TAGS=@no-existe pruebas` termina con error y muestra `No hay escenarios con los tags @no-existe`.
- Reportes y limpieza:

```bash
docker compose cp pruebas:/home/qa/app/results/. ./results   # ExtentPdf.pdf, test-output/Index.html, cucumber.json y cucumber.xml
docker compose down -v
```

En `results/ExtentPdf.pdf` tiene que haber una captura por cada paso de interfaz.

### 12. El CI: `.github/workflows/pruebas.yml`

Corre en cada push a `main`, en cada PR, los lunes (para probar que el pipeline fijado por digest y versión sigue reproduciendo en verde aunque no haya commits) y a mano, con los tags como parámetro. Un cambio sólo en `site/` o en un `.md` no corre la suite. Pasos:

1. `actions/checkout` fijada por SHA, sin guardar credenciales; el token del workflow es de sólo lectura.
2. `ci/prueba-subir-a-xray.sh`: corre `subir-a-xray.sh` con un `curl` falso que responde como Xray y comprueba que el PDF vaya al issue devuelto, que ningún secreto vaya como argumento y que, si Xray no devuelve clave, corte sin llamar a Jira.
3. El mismo `docker compose up` del paso 11, con `john`/`demo` (el CI no define `BANCO_USUARIO` ni `BANCO_CLAVE`).
4. Copia los reportes y los logs, escribe en el resumen de la corrida una tabla con escenarios, fallas, errores y omitidos, leída de `cucumber.xml` con Python, y comprueba que exista `results/ExtentPdf.pdf`.
5. Sólo si corrió `@regression` completo en `main` (nunca en una PR): arma el reporte para la página y lo guarda como artefacto `pagina-report` por 90 días (detalle en el paso 13).
6. Guarda `results/` como artefacto por 14 días.
7. Comprueba que `TAGS=@no-existe` falle.
8. Baja el entorno con `docker compose down -v`, aunque algo haya fallado.

Un segundo job, `keepalive`, reactiva el workflow por la API en cada corrida que no sea de una PR: GitHub pausa los cron de un repo sin actividad en 60 días.

Para verlo: hacer push a `main` y mirar la pestaña Actions, o `gh run watch <id> --exit-status`.

### 13. La página: `site/index.html` y `.github/workflows/pages.yml`

- `site/index.html`: página estática en inglés que lee `report/summary.json` y muestra cada escenario con su estado y duración, con un enlace al reporte de Extent en `/report/`.
- En `pruebas.yml`, el paso «Armar el reporte para la página» copia el HTML de Extent, lo renombra a `index.html`, le agrega `lang="en"` (Extent no lo pone), corrige las rutas de las capturas, fija los JS y CSS que Extent carga de CDNs por SHA con SRI, quita fechas y horas de la corrida, y escribe `summary.json` a partir de `cucumber.json`. Si Extent cambia y queda un recurso sin SRI o una fecha, el paso falla.
- `pages.yml` corre cuando `Pruebas` termina bien en `main`, cuando cambia `site/**` y a mano. Busca con `gh` la última corrida de push, lunes o manual que tenga `pagina-report` (nunca de una PR), arma `_site/` con la página y el reporte, guarda una copia en `report.tar.gz` (si el artefacto venció, la próxima vez reusa el reporte publicado) y publica con un job aparte, el único con `pages: write` e `id-token: write`.

En GitHub hay que elegir, una sola vez, Settings > Pages > Source: «GitHub Actions». Comprobación: `curl -sI https://<usuario>.github.io/<repo>/` responde 200.

### 14. Jenkins y Xray (opcional): `Jenkinsfile`, `scripts/subir-a-xray.sh`, `info.json`

- `Jenkinsfile`: parámetros `TAGS` y `SUBIR_A_XRAY`, el mismo `docker compose up` con el usuario tomado de la credencial `banco-usuario-prueba` (`withCredentials`), un nombre de proyecto de compose por build, y al final, siempre, copia los reportes, publica el JUnit, archiva `results/` y baja el entorno.
- Las pruebas van dentro de `catchError`: si alguna falla, el build queda en rojo pero la carga a Xray igual corre.
- Si `SUBIR_A_XRAY` está marcado, copia el reporte del contenedor y corre `subir-a-xray.sh` con las credenciales `xray-api`, `jira-basic` y `jira-sitio`. El script pide un token a Xray, importa `cucumber.json` como Test Execution con los datos de `info.json` (proyecto y Test Plan) y adjunta el PDF al issue. Los secretos van a `curl` por stdin, no como argumentos, y si Xray no devuelve la clave (`jq -e`), corta antes de llamar a Jira.

Las credenciales se cargan en el almacén de Jenkins con esos IDs; nunca en el repo.

## Errores en el camino

De la sección «Qué salió mal» del README y del historial de commits:

- **La compilación falló en CI con un `IllegalAccessError` de Lombok.** Venía como dependencia transitiva del adaptador de Extent y no funciona con Java 17. Se resolvió con `<proc>none</proc>`: el código no usa procesadores de anotaciones.
- **La prueba de API fallaba y la de interfaz no, con el mismo usuario.** La API corría primero y la base del banco todavía no tenía sus datos. Ahora `ejecutar.sh` llama a `initializeDB` antes de la suite.
- **El reporte de Extent no servía tal cual en GitHub Pages.** Se llama `Index.html` (Pages distingue mayúsculas) y apunta las capturas a `../test-output/screenshots/`, que fuera de su carpeta no existe. El CI lo renombra y corrige esas rutas.
- **La primera versión publicaba la página desde el workflow de pruebas.** Una corrida manual con `@api` reemplazaba el reporte completo por uno parcial, y un cambio en la página no salía mientras la suite estuviera en rojo. Se separó en `pages.yml` y sólo la regresión completa en `main` guarda el reporte.
- **Un filtro de tags mal escrito (`@smok`) terminaba en verde con 0 pruebas.** Primero se agregó el control en `ejecutar.sh`; después se vio que con 0 escenarios el adaptador de Extent puede cortar antes de que se escriba `cucumber.xml`, así que ahora se exige al menos un escenario en el JUnit, y el CI comprueba que `@no-existe` falle.
- **La carga a Xray desde Jenkins no encontraba el reporte,** que quedaba dentro del contenedor, y pasaba los secretos como argumentos de `curl`, visibles con `ps`. Ahora copia el reporte antes y manda los secretos por stdin.
- **`docker compose cp` y `docker compose down` exigían las variables del usuario.** Se les dio el valor por defecto `john`/`demo` en `docker-compose.yml`.

## Cómo saber que quedó bien

- `docker compose up ...` termina con `Tests run: 6, Failures: 0` y código 0.
- `TAGS=@no-existe` falla con «No hay escenarios».
- La corrida de `Pruebas` en `main` queda en verde y deja los artefactos `reporte-<n>` y `pagina-report`.
- La corrida de `Página` queda en verde y la página responde 200 con el último reporte.
