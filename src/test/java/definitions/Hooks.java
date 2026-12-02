package definitions;

import static constans.Constant.URL_INICIO;

import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;

import baseConfig.DriverContext;
import io.cucumber.java.After;
import io.cucumber.java.AfterStep;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;

/** Abre y cierra el navegador en los escenarios de interfaz (los de @api no lo necesitan) y guarda la evidencia. */
public class Hooks {
	@Before("not @api")
	public void abrirNavegador() {
		DriverContext.setUp(URL_INICIO);
	}

	@After("not @api")
	public void cerrarNavegador() {
		DriverContext.quitDriver();
	}

	@AfterStep("not @api")
	public void capturarEvidencia(Scenario scenario) {
		byte[] captura = ((TakesScreenshot) DriverContext.getDriver()).getScreenshotAs(OutputType.BYTES);
		scenario.attach(captura, "image/png", (scenario.isFailed() ? "[FALLA]" : "[OK]") + " captura del paso");
	}
}
