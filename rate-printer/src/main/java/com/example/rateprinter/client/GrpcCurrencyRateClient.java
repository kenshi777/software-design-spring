package com.example.rateprinter.client;

import com.example.currencyrate.grpc.CurrencyRateRequest;
import com.example.currencyrate.grpc.CurrencyRateResponse;
import com.example.currencyrate.grpc.CurrencyRateServiceGrpc;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

@Component
public class GrpcCurrencyRateClient implements CurrencyRateClient {

    private static final Logger logger = LoggerFactory.getLogger(GrpcCurrencyRateClient.class);

    @Value("${grpc.client.currency-rate-provider.host:localhost}")
    private String host;

    @Value("${grpc.client.currency-rate-provider.port:9090}")
    private int port;

    private ManagedChannel channel;
    private CurrencyRateServiceGrpc.CurrencyRateServiceBlockingStub blockingStub;

    @PostConstruct
    public void init() {
        channel = ManagedChannelBuilder.forAddress(host, port)
                .usePlaintext()
                .build();
        blockingStub = CurrencyRateServiceGrpc.newBlockingStub(channel);
        logger.info("gRPC Client connected to {}:{}", host, port);
    }

    @PreDestroy
    public void shutdown() {
        if (channel != null && !channel.isShutdown()) {
            channel.shutdown();
        }
    }

    @Override
    public double getCurrencyRate(String currencyPair) {
        CurrencyRateRequest request = CurrencyRateRequest.newBuilder()
                .setCurrencyPair(currencyPair)
                .build();

        CurrencyRateResponse response = blockingStub.getCurrencyRate(request);
        return response.getRate();
    }
}
