package com.example.rateprinter.service;

import com.example.rateprinter.client.CurrencyRateClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class RatePrinterService {

    private static final String CURRENCY_PAIR = "USDRUB";
    private final CurrencyRateClient currencyRateClient;

    @Autowired
    public RatePrinterService(CurrencyRateClient currencyRateClient) {
        this.currencyRateClient = currencyRateClient;
    }

    @Scheduled(fixedRate = 5000)
    public void printCurrencyRate() {
        try {
            double rate = currencyRateClient.getCurrencyRate(CURRENCY_PAIR);
            System.out.println("Current " + CURRENCY_PAIR + " rate: " + String.format("%.2f", rate));
        } catch (Exception e) {
            System.err.println("Error fetching currency rate: " + e.getMessage());
        }
    }
}
