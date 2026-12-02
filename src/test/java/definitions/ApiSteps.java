package definitions;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.lessThan;
import static org.hamcrest.Matchers.notNullValue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import constans.Constant;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.restassured.http.ContentType;

/** Pruebas de la API REST de ParaBank con REST Assured: no abren navegador. */
public class ApiSteps {
	private int idCliente;

	@Given("el usuario de prueba se autentica en la API")
	public void el_usuario_de_prueba_se_autentica_en_la_api() {
		idCliente = autenticar();
	}

	private int autenticar() {
		return given().accept(ContentType.JSON)
			.when().get(Constant.URL_API + "/login/{usuario}/{clave}", Constant.usuario(), Constant.clave())
			.then().statusCode(200).body("id", notNullValue())
			.extract().path("id");
	}

	@Then("la API devuelve sus cuentas con numero y saldo")
	public void la_api_devuelve_sus_cuentas_con_numero_y_saldo() {
		given().accept(ContentType.JSON)
			.when().get(Constant.URL_API + "/customers/{id}/accounts", idCliente)
			.then().statusCode(200)
			.body("size()", greaterThan(0))
			.body("id", everyItem(notNullValue()))
			.body("balance", everyItem(notNullValue()));
	}

	@Then("con una clave incorrecta la API responde error")
	public void con_una_clave_incorrecta_la_api_responde_error() {
		given().accept(ContentType.JSON)
			.when().get(Constant.URL_API + "/login/{usuario}/{clave}", Constant.usuario(), "clave-incorrecta")
			.then().statusCode(allOf(greaterThanOrEqualTo(400), lessThan(500)))
			.body(containsString("Invalid username and/or password"));
	}

	/** Saldo de cada cuenta del usuario de prueba, en centavos, por número de cuenta. */
	public Map<String, Long> saldosEnCentavos() {
		List<Map<String, Object>> cuentas = given().accept(ContentType.JSON)
			.when().get(Constant.URL_API + "/customers/{id}/accounts", autenticar())
			.then().statusCode(200)
			.extract().jsonPath().getList("$");
		Map<String, Long> saldos = new HashMap<>();
		for (Map<String, Object> c : cuentas) {
			saldos.put(String.valueOf(c.get("id")), Math.round(((Number) c.get("balance")).doubleValue() * 100));
		}
		return saldos;
	}
}
