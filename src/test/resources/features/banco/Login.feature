@BANCO-1
Feature: Ingreso al home banking
	Como cliente del banco quiero ingresar con mi usuario para operar mis cuentas.

	Background:
		Given ingreso a la aplicacion web y navego a la url de banco

	@TEST_BANCO-2 @regression @smoke
	Scenario: Ingreso con usuario valido
		When ingreso con el usuario de prueba
		Then veo el resumen de mis cuentas

	@TEST_BANCO-3 @regression
	Scenario: Ingreso con clave invalida
		When ingreso con el usuario de prueba y la clave "clave-incorrecta"
		Then veo el mensaje de error "could not be verified"
