package com.predix.matching;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PredixMatchingEngineApplication {

    public static void main(String[] args) {
        SpringApplication.run(PredixMatchingEngineApplication.class, args);
    }
}
