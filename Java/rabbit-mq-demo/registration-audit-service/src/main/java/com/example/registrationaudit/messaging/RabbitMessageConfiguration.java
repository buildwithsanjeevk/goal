package com.example.registrationaudit.messaging;

import java.util.Map;

import org.springframework.amqp.support.converter.DefaultClassMapper;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class RabbitMessageConfiguration {

	@Bean
	DefaultClassMapper userRegisteredEventClassMapper() {
		DefaultClassMapper classMapper = new DefaultClassMapper();
		classMapper.setIdClassMapping(Map.of(UserRegisteredEvent.TYPE_ID, UserRegisteredEvent.class));
		return classMapper;
	}

	@Bean
	JacksonJsonMessageConverter jacksonJsonMessageConverter(DefaultClassMapper userRegisteredEventClassMapper) {
		JacksonJsonMessageConverter converter = new JacksonJsonMessageConverter();
		converter.setClassMapper(userRegisteredEventClassMapper);
		return converter;
	}
}
