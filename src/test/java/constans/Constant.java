package constans;

/**
 * Configuración por variables de entorno (o propiedades de sistema), sin valores secretos en el código.
 * BANCO_URL apunta a ParaBank; BANCO_USUARIO y BANCO_CLAVE son las credenciales de prueba;
 * SELENIUM_REMOTE_URL, si existe, usa un Selenium Grid en lugar de un Chrome local.
 */
public class Constant {
	public static final String RESULTS_PATH = System.getProperty("user.dir") + "/results";
	public static final String URL_BANCO = config("BANCO_URL", "http://localhost:8080/parabank");
	public static final String URL_INICIO = URL_BANCO + "/index.htm";
	public static final String URL_API = URL_BANCO + "/services/bank";
	public static final String SELENIUM_REMOTE_URL = config("SELENIUM_REMOTE_URL", "");

	public static String usuario() { return requerida("BANCO_USUARIO"); }
	public static String clave() { return requerida("BANCO_CLAVE"); }

	static String config(String nombre, String porDefecto) {
		String valor = System.getProperty(nombre, System.getenv(nombre));
		return valor == null || valor.isBlank() ? porDefecto : valor;
	}

	static String requerida(String nombre) {
		String valor = config(nombre, "");
		if (valor.isEmpty()) throw new IllegalStateException("Falta la variable " + nombre + " (ver README).");
		return valor;
	}
}
