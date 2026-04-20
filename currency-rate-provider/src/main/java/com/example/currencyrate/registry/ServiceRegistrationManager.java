package com.example.currencyrate.registry;

import com.example.common.registry.RegistrationException;
import com.example.common.registry.ServiceInstance;
import com.example.common.registry.ServiceRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

@Component
public class ServiceRegistrationManager {

    private static final Logger logger = LoggerFactory.getLogger(ServiceRegistrationManager.class);

    private final ServiceRegistry serviceRegistry;
    private ServiceInstance currentInstance;

    @Value("${spring.application.name}")
    private String serviceName;

    @Value("${service.instance.id}")
    private String instanceId;

    @Value("${service.instance.host}")
    private String host;

    @Value("${service.instance.port}")
    private int port;

    @Autowired
    public ServiceRegistrationManager(ServiceRegistry serviceRegistry) {
        this.serviceRegistry = serviceRegistry;
    }

    @PostConstruct
    public void registerService() {
        currentInstance = new ServiceInstance(
            instanceId,
            serviceName,
            host,
            port,
            System.currentTimeMillis()
        );

        try {
            serviceRegistry.register(currentInstance);
            logger.info("Service registered: {} at {}:{}", instanceId, host, port);
        } catch (RegistrationException e) {
            logger.error("Failed to register service: {}", e.getMessage(), e);
            throw new RuntimeException("Service registration failed", e);
        }
    }

    @PreDestroy
    public void deregisterService() {
        if (currentInstance != null) {
            try {
                serviceRegistry.deregister(currentInstance);
                logger.info("Service deregistered: {}", instanceId);
            } catch (RegistrationException e) {
                logger.error("Failed to deregister service: {}", e.getMessage());
            }
        }
    }
}
