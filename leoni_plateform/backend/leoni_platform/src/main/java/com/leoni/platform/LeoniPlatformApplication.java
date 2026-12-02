package com.leoni.platform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class LeoniPlatformApplication {

	public static void main(String[] args) {
		SpringApplication.run(LeoniPlatformApplication.class, args);
	}
}