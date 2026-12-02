package pages;

import java.time.Duration;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import baseConfig.DriverContext;

/** Apertura de cuentas y transferencias. Las listas de cuentas se cargan por AJAX: se espera a que tengan opciones. */
public class CuentasPage {
	private final WebDriver driver = DriverContext.getDriver();
	private final WebDriverWait espera = new WebDriverWait(driver, Duration.ofSeconds(15));

	private final By tipoCuenta = By.id("type");
	private final By cuentaOrigen = By.id("fromAccountId");
	private final By cuentaDestino = By.id("toAccountId");
	private final By abrir = By.cssSelector("#openAccountForm input[type='button']");
	private final By resultadoApertura = By.id("openAccountResult");
	private final By numeroNuevaCuenta = By.id("newAccountId");
	private final By monto = By.id("amount");
	private final By transferir = By.cssSelector("#transferForm input[type='submit']");
	private final By resultadoTransferencia = By.id("showResult");
	private final By montoTransferido = By.id("amountResult");

	public void irA(String opcionDelMenu) {
		espera.until(ExpectedConditions.elementToBeClickable(By.linkText(opcionDelMenu))).click();
	}

	public String abrirCuenta(String tipo) {
		new Select(espera.until(ExpectedConditions.visibilityOfElementLocated(tipoCuenta))).selectByVisibleText(tipo);
		esperarOpciones(cuentaOrigen);
		driver.findElement(abrir).click();
		espera.until(ExpectedConditions.visibilityOfElementLocated(resultadoApertura));
		return espera.until(d -> {
			String numero = d.findElement(numeroNuevaCuenta).getText();
			return numero.isEmpty() ? null : numero;
		});
	}

	public String transferir(String importe) {
		espera.until(ExpectedConditions.visibilityOfElementLocated(monto)).sendKeys(importe);
		esperarOpciones(cuentaOrigen);
		esperarOpciones(cuentaDestino);
		Select destino = new Select(driver.findElement(cuentaDestino));
		if (destino.getOptions().size() > 1) destino.selectByIndex(1); // origen y destino distintos
		driver.findElement(transferir).click();
		espera.until(ExpectedConditions.visibilityOfElementLocated(resultadoTransferencia));
		return espera.until(d -> {
			String texto = d.findElement(montoTransferido).getText();
			return texto.isEmpty() ? null : texto;
		});
	}

	public String tituloDelResultado(String idContenedor) {
		return driver.findElement(By.cssSelector("#" + idContenedor + " h1.title")).getText();
	}

	public String textoDelResultado(String id) {
		return driver.findElement(By.id(id)).getText();
	}

	private void esperarOpciones(By lista) {
		espera.until(d -> new Select(d.findElement(lista)).getOptions().size() > 0);
	}
}
