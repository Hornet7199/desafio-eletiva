package com.smartenergy.smartenergy;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Emulador desligado no teste: sem EMQX disponivel, o contexto deve subir mesmo assim.
@SpringBootTest(properties = "smartenergy.simulador.habilitado=false")
class SmartenergyApplicationTests {

	@Test
	void contextLoads() {
	}

}
