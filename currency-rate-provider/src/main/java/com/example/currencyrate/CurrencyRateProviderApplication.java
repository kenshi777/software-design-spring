package com.example.currencyrate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@ComponentScan(basePackages = {"com.example.currencyrate", "com.example.common"})
public class CurrencyRateProviderApplication {

    private static final Logger logger = LoggerFactory.getLogger(CurrencyRateProviderApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(CurrencyRateProviderApplication.class, args);
    }

    @Bean
    CommandLineRunner logVersion(
            @Value("${info.app.name:currency-rate-provider}") String appName,
            @Value("${info.app.version:unknown}") String appVersion) {
        return args -> logger.info("Starting {} version {}", appName, appVersion);
    }
}
