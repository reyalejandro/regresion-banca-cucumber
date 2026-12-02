package baseConfig;

import org.openqa.selenium.WebDriver;

public class DriverContext {

  private static DriverManager driverManager = new DriverManager();

  public static void setUp(String ambURL) {
	    System.out.println("Driver Context /Url: " + ambURL);
	    driverManager.resolveDriver(ambURL);
  }

  public static WebDriver getDriver() {
    return driverManager.getDriver();
  }

  public static void quitDriver() {
	  if (driverManager != null) {
		  driverManager.getDriver().quit();
      }

  }

}
