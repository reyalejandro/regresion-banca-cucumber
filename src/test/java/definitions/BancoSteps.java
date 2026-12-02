package definitions;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Map;

import constans.Constant;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import pages.CuentasPage;
import pages.LoginPage;

public class BancoSteps {
	private final ApiSteps api; // la inyecta PicoContainer: los saldos se leen por la API, no por la interfaz
	private LoginPage login;
	private CuentasPage cuentas;
	private String nuevaCuenta;
	private String montoTransferido;
	private Map<String, Long> saldosAntes;

	public BancoSteps(ApiSteps api) {
		this.api = api;
	}

	@When("ingreso con el usuario de prueba")
	public void ingreso_con_el_usuario_de_prueba() {
		login = new LoginPage();
		login.ingresar(Constant.usuario(), Constant.clave());
	}

	@When("ingreso con el usuario de prueba y la clave {string}")
	public void ingreso_con_el_usuario_de_prueba_y_la_clave(String clave) {
		login = new LoginPage();
		login.ingresar(Constant.usuario(), clave);
	}

	@Then("veo el resumen de mis cuentas")
	public void veo_el_resumen_de_mis_cuentas() {
		assertEquals("Accounts Overview", login.tituloResumen());
	}

	@Then("veo el mensaje de error {string}")
	public void veo_el_mensaje_de_error(String esperado) {
		String mensaje = login.mensajeDeError();
		assertTrue("Mensaje recibido: " + mensaje, mensaje.contains(esperado));
	}

	@When("abro una cuenta {string}")
	public void abro_una_cuenta(String tipo) {
		cuentas = new CuentasPage();
		cuentas.irA("Open New Account");
		nuevaCuenta = cuentas.abrirCuenta(tipo);
	}

	@Then("veo la confirmacion con el numero de la cuenta nueva")
	public void veo_la_confirmacion_con_el_numero_de_la_cuenta_nueva() {
		assertEquals("Account Opened!", cuentas.tituloDelResultado("openAccountResult"));
		assertTrue("Número de cuenta inválido: " + nuevaCuenta, nuevaCuenta.matches("\\d+"));
	}

	@When("transfiero {string} entre mis cuentas")
	public void transfiero_entre_mis_cuentas(String importe) {
		saldosAntes = api.saldosEnCentavos();
		cuentas = new CuentasPage();
		cuentas.irA("Transfer Funds");
		montoTransferido = cuentas.transferir(importe);
	}

	@Then("veo la transferencia completa por {string}")
	public void veo_la_transferencia_completa_por(String esperado) {
		assertEquals("Transfer Complete!", cuentas.tituloDelResultado("showResult"));
		assertEquals(esperado, montoTransferido);
		// La transferencia tiene que mover el dinero: baja el origen y sube el destino en el mismo importe
		long centavos = Math.round(Double.parseDouble(esperado.replaceAll("[^0-9.]", "")) * 100);
		String origen = cuentas.textoDelResultado("fromAccountIdResult");
		String destino = cuentas.textoDelResultado("toAccountIdResult");
		Map<String, Long> saldosDespues = api.saldosEnCentavos();
		assertEquals("Saldo de la cuenta origen " + origen, saldosAntes.get(origen) - centavos, (long) saldosDespues.get(origen));
		assertEquals("Saldo de la cuenta destino " + destino, saldosAntes.get(destino) + centavos, (long) saldosDespues.get(destino));
	}
}
