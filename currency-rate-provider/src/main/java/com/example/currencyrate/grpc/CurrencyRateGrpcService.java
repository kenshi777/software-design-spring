package com.example.currencyrate.grpc;

import com.example.currencyrate.service.CurrencyRateService;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class CurrencyRateGrpcService extends CurrencyRateServiceGrpc.CurrencyRateServiceImplBase {

    private static final Logger logger = LoggerFactory.getLogger(CurrencyRateGrpcService.class);

    private final CurrencyRateService currencyRateService;

    @Autowired
    public CurrencyRateGrpcService(CurrencyRateService currencyRateService) {
        this.currencyRateService = currencyRateService;
    }

    @Override
    public void getCurrencyRate(CurrencyRateRequest request,
                                StreamObserver<CurrencyRateResponse> responseObserver) {
        String currencyPair = request.getCurrencyPair();

        if (currencyPair == null || currencyPair.trim().isEmpty()) {
            logger.warn("Invalid request: currency pair is null or empty");
            responseObserver.onError(Status.INVALID_ARGUMENT
                    .withDescription("Currency pair cannot be null or empty")
                    .asRuntimeException());
            return;
        }

        logger.info("Received request: currencyPair={}", currencyPair);

        double rate = currencyRateService.getCurrencyRate(currencyPair);

        CurrencyRateResponse response = CurrencyRateResponse.newBuilder()
                .setCurrencyPair(currencyPair)
                .setRate(rate)
                .build();

        logger.info("Sending response: currencyPair={}, rate={}", currencyPair, String.format("%.2f", rate));

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }
}
