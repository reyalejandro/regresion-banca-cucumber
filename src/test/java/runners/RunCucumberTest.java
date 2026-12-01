package runners;

import org.junit.runner.RunWith;

import io.cucumber.junit.Cucumber;
import io.cucumber.junit.CucumberOptions;

/**
 * Corre todas las features. Qué escenarios se ejecutan se elige con -Dcucumber.filter.tags
 * (por ejemplo "@smoke" o "@regression and not @api"); el JSON y el XML alimentan Xray y Jenkins.
 */
@RunWith(Cucumber.class)
@CucumberOptions(glue = { "definitions" },
		features = "src/test/resources/features",
		plugin = { "pretty",
				"com.aventstack.extentreports.cucumber.adapter.ExtentCucumberAdapter:",
				"json:results/cucumber.json",
				"junit:results/cucumber.xml" },
		monochrome = true)
public class RunCucumberTest {
}
