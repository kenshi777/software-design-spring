package com.example.currencyrate.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Random;

@Service
public class CurrencyRateServiceImpl implements CurrencyRateService {
    private final Random random;
    private final double baseRate;
    private final double variation;

    @Autowired
    public CurrencyRateServiceImpl(
            Random random,
            @Value("${currency-rate.base-rate:90.0}") double baseRate,
            @Value("${currency-rate.variation:5.0}") double variation) {
        this.random = random;
        this.baseRate = baseRate;
        this.variation = variation;
    }

    @Override
    public double getCurrencyRate(String currencyPair) {
        double variationAmount = (random.nextDouble() * 2 - 1) * variation;
        return baseRate + variationAmount;
    }
}
