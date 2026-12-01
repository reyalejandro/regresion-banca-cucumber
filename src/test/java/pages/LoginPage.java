package pages;

import java.time.Duration;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import baseConfig.DriverContext;

/** Panel de ingreso y resumen de cuentas de ParaBank. Esperas explícitas, sin pausas fijas. */
public class LoginPage {
	private final WebDriver driver = DriverContext.getDriver();
	private final WebDriverWait espera = new WebDriverWait(driver, Duration.ofSeconds(15));

	private final By usuario = By.name("username");
	private final By clave = By.name("password");
	private final By ingresar = By.cssSelector("#loginPanel input[type='submit']");
	private final By titulo = By.cssSelector("#rightPanel h1.title");
	private final By tablaCuentas = By.id("accountTable");
	private final By error = By.cssSelector("#rightPanel p.error");

	public void ingresar(String user, String pass) {
		espera.until(ExpectedConditions.visibilityOfElementLocated(usuario)).sendKeys(user);
		driver.findElement(clave).sendKeys(pass);
		driver.findElement(ingresar).click();
	}

	public String tituloResumen() {
		espera.until(ExpectedConditions.visibilityOfElementLocated(tablaCuentas));
		return driver.findElement(titulo).getText();
	}

	public String mensajeDeError() {
		return espera.until(ExpectedConditions.visibilityOfElementLocated(error)).getText();
	}
}
