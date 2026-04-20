package com.example.currencyrate.grpc;

import io.grpc.ForwardingServerCallListener.SimpleForwardingServerCallListener;
import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.grpc.Status;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

@Component
public class GrpcMetricsInterceptor implements ServerInterceptor {

    private final MeterRegistry meterRegistry;

    public GrpcMetricsInterceptor(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    @Override
    public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
            ServerCall<ReqT, RespT> call,
            Metadata headers,
            ServerCallHandler<ReqT, RespT> next) {

        String methodName = call.getMethodDescriptor().getFullMethodName();
        String peer = call.getAttributes().get(io.grpc.Grpc.TRANSPORT_ATTR_REMOTE_ADDR) != null
                ? call.getAttributes().get(io.grpc.Grpc.TRANSPORT_ATTR_REMOTE_ADDR).toString()
                : "unknown";

        Instant start = Instant.now();

        ServerCall<ReqT, RespT> wrappedCall = new io.grpc.ForwardingServerCall.SimpleForwardingServerCall<>(call) {
            @Override
            public void close(Status status, Metadata trailers) {
                Duration duration = Duration.between(start, Instant.now());

                Counter.builder("grpc.server.requests")
                        .tag("method", methodName)
                        .tag("client", peer)
                        .tag("status", status.getCode().name())
                        .register(meterRegistry)
                        .increment();

                Timer.builder("grpc.server.duration")
                        .tag("method", methodName)
                        .tag("client", peer)
                        .publishPercentiles(0.5, 0.75, 0.95, 0.99)
                        .publishPercentileHistogram()
                        .register(meterRegistry)
                        .record(duration);

                if (isServerError(status.getCode())) {
                    Counter.builder("grpc.server.errors")
                            .tag("method", methodName)
                            .tag("client", peer)
                            .tag("status", status.getCode().name())
                            .register(meterRegistry)
                            .increment();
                }

                super.close(status, trailers);
            }
        };

        return new SimpleForwardingServerCallListener<>(next.startCall(wrappedCall, headers)) {};
    }

    private boolean isServerError(Status.Code code) {
        return code == Status.Code.INTERNAL
                || code == Status.Code.UNKNOWN
                || code == Status.Code.UNAVAILABLE
                || code == Status.Code.DATA_LOSS
                || code == Status.Code.DEADLINE_EXCEEDED;
    }
}
