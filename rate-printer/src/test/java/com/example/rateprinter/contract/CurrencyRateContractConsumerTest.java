package com.example.rateprinter.contract;

import au.com.dius.pact.consumer.MessagePactBuilder;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.consumer.junit5.ProviderType;
import au.com.dius.pact.core.model.PactSpecVersion;
import au.com.dius.pact.core.model.annotations.Pact;
import au.com.dius.pact.core.model.messaging.Message;
import au.com.dius.pact.core.model.messaging.MessagePact;
import com.example.currencyrate.grpc.CurrencyRateResponse;
import com.google.protobuf.util.JsonFormat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(
        providerName = "currency-rate-provider",
        providerType = ProviderType.ASYNCH,
        pactVersion = PactSpecVersion.V3
)
public class CurrencyRateContractConsumerTest {

    private static final String CONSUMER_NAME = "rate-printer";
    private static final String CURRENCY_PAIR = "USDRUB";

    
    @Pact(consumer = CONSUMER_NAME)
    public MessagePact validCurrencyRateRequest(MessagePactBuilder builder) {
        PactDslJsonBody body = new PactDslJsonBody()
                .stringValue("currencyPair", CURRENCY_PAIR)
                .decimalType("rate", 90.0); // matching rule: any decimal, 90.0 is the example

        return builder
                .expectsToReceive("a currency rate response for USDRUB")
                .withMetadata(meta -> meta
                        .add("contentType", "application/json")
                        .add("requestCurrencyPair", CURRENCY_PAIR))
                .withContent(body)
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "validCurrencyRateRequest")
    void shouldParseValidCurrencyRateResponse(List<Message> messages) throws Exception {
        assertTrue(!messages.isEmpty(), "Contract must define at least one interaction");

        Message message = messages.get(0);
        String jsonBody = message.contentsAsString();

        CurrencyRateResponse.Builder responseBuilder = CurrencyRateResponse.newBuilder();
        JsonFormat.parser().ignoringUnknownFields().merge(jsonBody, responseBuilder);
        CurrencyRateResponse response = responseBuilder.build();

        assertEquals(CURRENCY_PAIR, response.getCurrencyPair());
        assertTrue(response.getRate() > 0, "Rate must be positive");
    }
}
