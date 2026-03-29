package com.example.rateprinter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@ComponentScan(basePackages = {"com.example.rateprinter", "com.example.common"})
public class RatePrinterApplication {

    private static final Logger logger = LoggerFactory.getLogger(RatePrinterApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(RatePrinterApplication.class, args);
    }

    @Bean
    CommandLineRunner logVersion(
            @Value("${info.app.name:rate-printer}") String appName,
            @Value("${info.app.version:unknown}") String appVersion) {
        return args -> logger.info("Starting {} version {}", appName, appVersion);
    }
}
