package com.example.rateprinter.client;

import com.example.common.loadbalancer.LoadBalancer;
import com.example.common.registry.DiscoveryException;
import com.example.common.registry.ServiceDiscovery;
import com.example.common.registry.ServiceInstance;
import com.example.currencyrate.grpc.CurrencyRateRequest;
import com.example.currencyrate.grpc.CurrencyRateResponse;
import com.example.currencyrate.grpc.CurrencyRateServiceGrpc;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Primary
public class LoadBalancedCurrencyRateClient implements CurrencyRateClient {

    private static final Logger logger = LoggerFactory.getLogger(LoadBalancedCurrencyRateClient.class);

    private final ServiceDiscovery serviceDiscovery;
    private final LoadBalancer loadBalancer;
    private final Map<String, ManagedChannel> channelCache;
    private List<ServiceInstance> availableInstances;

    @Value("${service.discovery.service-name}")
    private String serviceName;

    @Autowired
    public LoadBalancedCurrencyRateClient(
            ServiceDiscovery serviceDiscovery,
            @org.springframework.beans.factory.annotation.Qualifier("roundRobinLoadBalancer") LoadBalancer loadBalancer) {
        this.serviceDiscovery = serviceDiscovery;
        this.loadBalancer = loadBalancer;
        this.channelCache = new ConcurrentHashMap<>();
        this.availableInstances = new ArrayList<>();
    }

    @PostConstruct
    public void initialize() {
        refreshInstances();

        serviceDiscovery.addServiceChangeListener(serviceName,
            (name, instances) -> {
                logger.info("Service instances updated: {} instance(s) available", instances.size());
                updateInstances(instances);
            });

        logger.info("LoadBalancedCurrencyRateClient initialized with {} instance(s)", availableInstances.size());
    }

    private void refreshInstances() {
        try {
            availableInstances = serviceDiscovery.discoverInstances(serviceName);
            logger.info("Discovered {} instance(s) of {}", availableInstances.size(), serviceName);

            if (availableInstances.isEmpty()) {
                logger.warn("No instances discovered for service: {}", serviceName);
            }
        } catch (DiscoveryException e) {
            logger.error("Failed to discover services: {}", e.getMessage());
            availableInstances = new ArrayList<>();
        }
    }

    private synchronized void updateInstances(List<ServiceInstance> instances) {
        java.util.Set<String> currentInstanceIds = instances.stream()
            .map(ServiceInstance::getInstanceId)
            .collect(java.util.stream.Collectors.toSet());

        channelCache.entrySet().removeIf(entry -> {
            if (!currentInstanceIds.contains(entry.getKey())) {
                logger.info("Closing channel to removed instance: {}", entry.getKey());
                entry.getValue().shutdown();
                return true;
            }
            return false;
        });

        availableInstances = new ArrayList<>(instances);

        if (!availableInstances.isEmpty()) {
            logger.info("Active instances:");
            for (ServiceInstance instance : availableInstances) {
                logger.info("  - {} @ {}:{}", instance.getInstanceId(), instance.getHost(), instance.getPort());
            }
        }
    }

    @Override
    public double getCurrencyRate(String currencyPair) {
        ServiceInstance instance = loadBalancer.selectInstance(availableInstances);

        if (instance == null) {
            throw new RuntimeException("No available service instances for: " + serviceName);
        }

        ManagedChannel channel = getOrCreateChannel(instance);

        CurrencyRateServiceGrpc.CurrencyRateServiceBlockingStub stub =
            CurrencyRateServiceGrpc.newBlockingStub(channel);

        CurrencyRateRequest request = CurrencyRateRequest.newBuilder()
            .setCurrencyPair(currencyPair)
            .build();

        try {
            logger.info("Sending request to {}: currencyPair={}", instance.getInstanceId(), currencyPair);
            CurrencyRateResponse response = stub.getCurrencyRate(request);
            logger.info("Received response from {}: currencyPair={}, rate={}", instance.getInstanceId(), currencyPair, String.format("%.2f", response.getRate()));
            return response.getRate();
        } catch (Exception e) {
            logger.error("Error calling instance {}: {}", instance.getInstanceId(), e.getMessage());
            throw new RuntimeException("Failed to get currency rate", e);
        }
    }

    private ManagedChannel getOrCreateChannel(ServiceInstance instance) {
        return channelCache.computeIfAbsent(instance.getInstanceId(), id -> {
            logger.info("Creating new channel to: {}:{}", instance.getHost(), instance.getPort());
            return ManagedChannelBuilder
                .forAddress(instance.getHost(), instance.getPort())
                .usePlaintext()
                .build();
        });
    }

    @PreDestroy
    public void shutdown() {
        logger.info("Shutting down LoadBalancedCurrencyRateClient...");
        channelCache.values().forEach(ManagedChannel::shutdown);
        channelCache.clear();
        logger.info("All channels closed");
    }
}
