@BANCO-4
Feature: Operaciones con cuentas
	Como cliente quiero abrir cuentas y transferir dinero entre ellas.

	Background:
		Given ingreso a la aplicacion web y navego a la url de banco
		And ingreso con el usuario de prueba

	@TEST_BANCO-5 @regression @smoke
	Scenario: Apertura de una caja de ahorro
		When abro una cuenta "SAVINGS"
		Then veo la confirmacion con el numero de la cuenta nueva

	@TEST_BANCO-6 @regression
	Scenario: Transferencia entre cuentas propias
		When transfiero "25" entre mis cuentas
		Then veo la transferencia completa por "$25.00"
