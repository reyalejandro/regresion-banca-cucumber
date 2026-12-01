package definitions;

import static constans.Constant.URL_BANCO;
import static org.junit.Assert.assertTrue;

import baseConfig.DriverContext;
import io.cucumber.java.en.Given;

public class BackgroundBanco {

	@Given("ingreso a la aplicacion web y navego a la url de banco")
	public void ingreso_a_la_aplicacion_web_y_navego_a_la_url_de_banco() {
		String url = DriverContext.getDriver().getCurrentUrl();
		assertTrue("Se esperaba el sitio del banco y se abrió " + url, url.startsWith(URL_BANCO));
	}
}
