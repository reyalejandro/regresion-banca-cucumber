package definitions;

import static constans.Constant.URL_INICIO;

import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;

import baseConfig.DriverContext;
import constans.Navegador;
import io.cucumber.java.After;
import io.cucumber.java.AfterStep;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;

/** Abre y cierra el navegador en los escenarios de interfaz (los de @api no lo necesitan) y guarda la evidencia. */
public class Hooks {
	private static final String EVIDENCIA = System.getProperty("evidence", "fullEvidence");

	@Before("not @api")
	public void abrirNavegador() {
		DriverContext.setUp(Navegador.Chrome, URL_INICIO);
	}

	@After("not @api")
	public void cerrarNavegador() {
		DriverContext.quitDriver();
	}

	@AfterStep("not @api")
	public void capturarEvidencia(Scenario scenario) {
		if (scenario.isFailed()) {
			adjuntar(scenario, "[FALLA] captura del paso");
		} else if (EVIDENCIA.equalsIgnoreCase("fullEvidence")) {
			adjuntar(scenario, "[OK] captura del paso");
		}
	}

	private void adjuntar(Scenario scenario, String nombre) {
		byte[] captura = ((TakesScreenshot) DriverContext.getDriver()).getScreenshotAs(OutputType.BYTES);
		scenario.attach(captura, "image/png", nombre);
	}
}
