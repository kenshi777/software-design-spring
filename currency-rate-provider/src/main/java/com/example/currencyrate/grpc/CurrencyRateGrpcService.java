package com.example.currencyrate.grpc;

import com.example.currencyrate.service.CurrencyRateService;
import io.grpc.stub.StreamObserver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class CurrencyRateGrpcService extends CurrencyRateServiceGrpc.CurrencyRateServiceImplBase {

    private final CurrencyRateService currencyRateService;

    @Autowired
    public CurrencyRateGrpcService(CurrencyRateService currencyRateService) {
        this.currencyRateService = currencyRateService;
    }

    @Override
    public void getCurrencyRate(CurrencyRateRequest request,
                                StreamObserver<CurrencyRateResponse> responseObserver) {
        String currencyPair = request.getCurrencyPair();
        double rate = currencyRateService.getCurrencyRate(currencyPair);

        CurrencyRateResponse response = CurrencyRateResponse.newBuilder()
                .setCurrencyPair(currencyPair)
                .setRate(rate)
                .build();

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }
}
