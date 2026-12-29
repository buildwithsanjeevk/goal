package com.example.smsconsumer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SmsConsumerServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(SmsConsumerServiceApplication.class, args);
	}
}
