package com.factorypulse;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class FactoryPulseApplication {

    public static void main(String[] args) {
        SpringApplication.run(FactoryPulseApplication.class, args);
    }
}
