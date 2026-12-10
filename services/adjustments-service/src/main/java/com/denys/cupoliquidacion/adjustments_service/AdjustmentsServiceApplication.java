package com.denys.cupoliquidacion.adjustments_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AdjustmentsServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(AdjustmentsServiceApplication.class, args);
	}

}
