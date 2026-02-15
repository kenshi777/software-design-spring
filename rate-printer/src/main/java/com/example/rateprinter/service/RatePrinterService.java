package com.example.rateprinter.service;

import com.example.rateprinter.client.CurrencyRateClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class RatePrinterService {

    private static final Logger logger = LoggerFactory.getLogger(RatePrinterService.class);

    private final CurrencyRateClient currencyRateClient;
    private final String currencyPair;

    @Autowired
    public RatePrinterService(
            CurrencyRateClient currencyRateClient,
            @Value("${rate-printer.currency-pair:USDRUB}") String currencyPair) {
        this.currencyRateClient = currencyRateClient;
        this.currencyPair = currencyPair;
    }

    @Scheduled(fixedRateString = "${rate-printer.fetch-interval-ms:5000}")
    public void printCurrencyRate() {
        try {
            double rate = currencyRateClient.getCurrencyRate(currencyPair);
            logger.info("Current {} rate: {}", currencyPair, String.format("%.2f", rate));
        } catch (Exception e) {
            logger.error("Error fetching currency rate: {}", e.getMessage(), e);
        }
    }
}
