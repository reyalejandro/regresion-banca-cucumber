package definitions;



import static org.junit.Assert.assertEquals;
import baseConfig.DriverContext;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import pages.BancoPage;
import util.MetodosGenericos;


public class PortabilidadFinanciera{
	
	BancoPage bancoPage = new BancoPage();
	
	@When("ingreso a portate o hazte cliente")
	public void ingreso_a_portate_o_hazte_cliente() throws Throwable {
		bancoPage.portateoHazteCliente();
		
	}
	
	@And("se selecciona portabilidad financiera")
	public void se_selecciona_portabilidad_financiera() throws Throwable {
		bancoPage.portaCliente();
	}
	
	@Then("se visualiza el home de portabilidad financiera")
	public void se_visualiza_el_home_de_portabilidad_financiera()throws Throwable {
	    MetodosGenericos.esperar(3);
		String url = DriverContext.getDriver().getCurrentUrl();
	    assertEquals("https://banco.example.com/", url);
	}
	
}
