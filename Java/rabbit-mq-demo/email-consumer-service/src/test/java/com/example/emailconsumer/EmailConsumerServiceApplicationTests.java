package com.example.emailconsumer;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.rabbitmq.listener.simple.auto-startup=false")
class EmailConsumerServiceApplicationTests {

	@Test
	void contextLoads() {
	}

}
