@BANCO-7 @api
Feature: API REST del banco
	Las mismas reglas que la interfaz, probadas directo contra el servicio.

	@TEST_BANCO-8 @regression @smoke
	Scenario: Consulta de cuentas del cliente
		Given el usuario de prueba se autentica en la API
		Then la API devuelve sus cuentas con numero y saldo

	@TEST_BANCO-9 @regression
	Scenario: Credenciales invalidas
		Then con una clave incorrecta la API responde error
