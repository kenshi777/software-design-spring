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

@Configuration
public class GrpcServerConfig {

    private static final Logger logger = LoggerFactory.getLogger(GrpcServerConfig.class);

    @Value("${grpc.server.port:9090}")
    private int grpcPort;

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

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            logger.info("Shutting down gRPC server");
            stop();
        }));
    }

    @PreDestroy
    public void stop() {
        if (server != null) {
            server.shutdown();
        }
    }
}
