package com.example.currencyrate.service;

import org.springframework.stereotype.Service;

import java.util.Random;

@Service
public class CurrencyRateServiceImpl implements CurrencyRateService {
    private final Random random;
    private static final double BASE_RATE = 90.0;
    private static final double VARIATION = 5.0;

    public CurrencyRateServiceImpl() {
        this.random = new Random();
    }

    @Override
    public double getCurrencyRate(String currencyPair) {
        double variation = (random.nextDouble() * 2 - 1) * VARIATION;
        return BASE_RATE + variation;
    }
}
