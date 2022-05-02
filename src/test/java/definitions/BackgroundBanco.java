package definitions;


import static constans.Constant.URL_BANCO;
import static org.junit.Assert.assertEquals;
import baseConfig.DriverContext;
import io.cucumber.java.en.Given;
import pages.BancoPage;
import util.MetodosGenericos;

public class BackgroundBanco{
	
	BancoPage bancoPage = new BancoPage();
	
	@Given("ingreso a la aplicacion web y navego a la url de banco")
	public void ingreso_a_la_aplicacion_web_y_navego_a_la_url_de_banco() {
	    MetodosGenericos.esperar(2);
		String url = DriverContext.getDriver().getCurrentUrl();
	    assertEquals(URL_BANCO, url);
		
	}
}
