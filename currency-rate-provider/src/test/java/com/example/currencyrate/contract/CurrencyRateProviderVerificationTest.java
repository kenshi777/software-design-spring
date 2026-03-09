package com.example.currencyrate.contract;

import au.com.dius.pact.provider.MessageAndMetadata;
import au.com.dius.pact.provider.PactVerifyProvider;
import au.com.dius.pact.provider.junit5.MessageTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.loader.PactBroker;
import com.example.currencyrate.CurrencyRateProviderApplication;
import com.example.currencyrate.grpc.CurrencyRateGrpcService;
import com.example.currencyrate.grpc.CurrencyRateRequest;
import com.example.currencyrate.grpc.CurrencyRateResponse;
import com.example.currencyrate.grpc.CurrencyRateServiceGrpc;
import com.example.currencyrate.registry.ServiceRegistrationManager;
import com.google.protobuf.util.JsonFormat;
import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.io.IOException;
import java.util.Map;

@SpringBootTest(
        classes = CurrencyRateProviderApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE
)
@Provider("currency-rate-provider")
@PactBroker(url = "${pact.broker.url:http://localhost:9292}")
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "currency-rate.base-rate=90.0",
        "currency-rate.variation=5.0"
})
public class CurrencyRateProviderVerificationTest {

    @MockBean
    private org.apache.curator.framework.CuratorFramework curatorFramework;
    @MockBean
    private com.example.common.registry.ServiceRegistry serviceRegistry;
    @MockBean
    private ServiceRegistrationManager serviceRegistrationManager;
    @MockBean
    private com.example.currencyrate.grpc.GrpcServerConfig grpcServerConfig;

    @Autowired
    private CurrencyRateGrpcService currencyRateGrpcService;

    private Server inProcessServer;
    private ManagedChannel inProcessChannel;
    private CurrencyRateServiceGrpc.CurrencyRateServiceBlockingStub blockingStub;

    @BeforeEach
    void configureTarget(PactVerificationContext context) throws IOException {
        String serverName = "pact-provider-" + System.nanoTime();

        inProcessServer = InProcessServerBuilder
                .forName(serverName)
                .directExecutor()
                .addService(currencyRateGrpcService)
                .build()
                .start();

        inProcessChannel = InProcessChannelBuilder
                .forName(serverName)
                .directExecutor()
                .build();

        blockingStub = CurrencyRateServiceGrpc.newBlockingStub(inProcessChannel);

        // MessageTestTarget tells Pact to call @PactVerifyProvider methods
        // rather than making HTTP requests.
        context.setTarget(new MessageTestTarget());
    }

    @AfterEach
    void tearDown() throws InterruptedException {
        if (inProcessChannel != null) {
            inProcessChannel.shutdown();
        }
        if (inProcessServer != null) {
            inProcessServer.shutdown();
        }
    }

    @PactVerifyProvider("a currency rate response for USDRUB")
    public MessageAndMetadata verifyValidCurrencyRateResponse() throws Exception {
        CurrencyRateRequest request = CurrencyRateRequest.newBuilder()
                .setCurrencyPair("USDRUB")
                .build();

        CurrencyRateResponse response = blockingStub.getCurrencyRate(request);

        String responseJson = JsonFormat.printer()
                .includingDefaultValueFields()
                .print(response);

        return new MessageAndMetadata(
                responseJson.getBytes(),
                Map.of("contentType", "application/json", "requestCurrencyPair", "USDRUB")
        );
    }

    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void pactVerificationTestTemplate(PactVerificationContext context) {
        context.verifyInteraction();
    }
}
