package baseConfig;

import java.net.MalformedURLException;
import java.net.URL;
import java.time.Duration;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.remote.RemoteWebDriver;

import constans.Constant;
import constans.Navegador;

/**
 * Crea el navegador. Con SELENIUM_REMOTE_URL usa el Selenium Grid (así corre en Docker y en CI);
 * sin ella, un Chrome local que Selenium Manager descarga solo.
 */
public class DriverManager {
	private WebDriver driver;

	protected void resolveDriver(Navegador nav, String ambURL) {
		if (nav != Navegador.Chrome) throw new IllegalArgumentException("Navegador no soportado: " + nav);
		ChromeOptions opciones = new ChromeOptions();
		opciones.addArguments("--headless=new", "--window-size=1366,900", "--disable-dev-shm-usage", "--no-sandbox");
		try {
			driver = Constant.SELENIUM_REMOTE_URL.isEmpty()
				? new ChromeDriver(opciones)
				: new RemoteWebDriver(new URL(Constant.SELENIUM_REMOTE_URL), opciones);
		} catch (MalformedURLException e) {
			throw new IllegalStateException("SELENIUM_REMOTE_URL inválida: " + Constant.SELENIUM_REMOTE_URL, e);
		}
		driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
		driver.manage().deleteAllCookies();
		driver.get(ambURL);
	}

	protected WebDriver getDriver() {
		return driver;
	}
}
