package com.lucasmorialdo.sentinelstream.fraud_engine;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.kafka.listener.auto-startup=false")
class FraudEngineApplicationTests {

	@Test
	void contextLoads() {
	}

}
