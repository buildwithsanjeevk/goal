package com.example.registrationmail.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

@Configuration(proxyBeanMethods = false)
public class S3Configuration {

	@Bean(destroyMethod = "close")
	S3Client s3Client(@Value("${app.s3.region}") String region) {
		return S3Client.builder()
				.region(Region.of(region))
				.build();
	}
}
