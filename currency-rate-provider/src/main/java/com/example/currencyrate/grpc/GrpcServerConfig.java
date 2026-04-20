package com.example.currencyrate.grpc;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.ServerInterceptors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.util.concurrent.TimeUnit;

@Configuration
public class GrpcServerConfig {

    private static final Logger logger = LoggerFactory.getLogger(GrpcServerConfig.class);

    @Value("${grpc.server.port:9090}")
    private int grpcPort;

    @Value("${grpc.server.shutdown-timeout-seconds:25}")
    private long shutdownTimeoutSeconds;

    private final CurrencyRateGrpcService currencyRateGrpcService;
    private final GrpcMetricsInterceptor grpcMetricsInterceptor;
    private Server server;

    @Autowired
    public GrpcServerConfig(CurrencyRateGrpcService currencyRateGrpcService,
                            GrpcMetricsInterceptor grpcMetricsInterceptor) {
        this.currencyRateGrpcService = currencyRateGrpcService;
        this.grpcMetricsInterceptor = grpcMetricsInterceptor;
    }

    @PostConstruct
    public void start() throws IOException {
        server = ServerBuilder.forPort(grpcPort)
                .addService(ServerInterceptors.intercept(currencyRateGrpcService, grpcMetricsInterceptor))
                .build()
                .start();

        logger.info("gRPC Server started on port {}", grpcPort);
    }

    @PreDestroy
    public void stop() {
        if (server == null || server.isShutdown()) {
            return;
        }
        logger.info("gRPC graceful shutdown started (timeout {}s)", shutdownTimeoutSeconds);
        server.shutdown();
        try {
            if (server.awaitTermination(shutdownTimeoutSeconds, TimeUnit.SECONDS)) {
                logger.info("gRPC server terminated gracefully");
            } else {
                logger.warn("gRPC server did not terminate within {}s, forcing shutdownNow()", shutdownTimeoutSeconds);
                server.shutdownNow();
                server.awaitTermination(5, TimeUnit.SECONDS);
            }
        } catch (InterruptedException e) {
            logger.warn("Interrupted while waiting for gRPC server shutdown, forcing shutdownNow()");
            server.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
