package com.example.rateprinter;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@ComponentScan(basePackages = {"com.example.rateprinter", "com.example.common"})
public class RatePrinterApplication {
    public static void main(String[] args) {
        SpringApplication.run(RatePrinterApplication.class, args);
    }
}
