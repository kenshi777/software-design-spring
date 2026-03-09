package com.example.common.registry.zookeeper;

import com.example.common.registry.RegistrationException;
import com.example.common.registry.ServiceInstance;
import com.example.common.registry.ServiceRegistry;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.x.discovery.ServiceDiscovery;
import org.apache.curator.x.discovery.ServiceDiscoveryBuilder;
import org.apache.curator.x.discovery.UriSpec;
import org.apache.curator.x.discovery.details.JsonInstanceSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PreDestroy;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ZookeeperServiceRegistry implements ServiceRegistry {

    private static final Logger logger = LoggerFactory.getLogger(ZookeeperServiceRegistry.class);

    private final CuratorFramework curatorFramework;
    private ServiceDiscovery<Void> serviceDiscovery;
    private final Map<String, org.apache.curator.x.discovery.ServiceInstance<Void>> registeredInstances;

    @Value("${zookeeper.base-path:/services}")
    private String basePath;

    @Autowired
    public ZookeeperServiceRegistry(CuratorFramework curatorFramework) {
        this.curatorFramework = curatorFramework;
        this.registeredInstances = new ConcurrentHashMap<>();
    }

    @jakarta.annotation.PostConstruct
    public void init() {
        this.serviceDiscovery = ServiceDiscoveryBuilder.builder(Void.class)
            .client(curatorFramework)
            .basePath(basePath)
            .serializer(new JsonInstanceSerializer<>(Void.class))
            .build();

        try {
            this.serviceDiscovery.start();
            logger.info("Zookeeper ServiceDiscovery started with base path: {}", basePath);
        } catch (Exception e) {
            throw new RuntimeException("Failed to start ServiceDiscovery", e);
        }
    }

    @Override
    public void register(ServiceInstance instance) throws RegistrationException {
        try {
            org.apache.curator.x.discovery.ServiceInstance<Void> curatorInstance =
                org.apache.curator.x.discovery.ServiceInstance.<Void>builder()
                    .name(instance.getServiceName())
                    .id(instance.getInstanceId())
                    .address(instance.getHost())
                    .port(instance.getPort())
                    .uriSpec(new UriSpec("{scheme}://{address}:{port}"))
                    .build();

            serviceDiscovery.registerService(curatorInstance);
            registeredInstances.put(instance.getInstanceId(), curatorInstance);

            logger.info("Service registered: {} at {}:{}", instance.getInstanceId(), instance.getHost(), instance.getPort());

        } catch (Exception e) {
            throw new RegistrationException("Failed to register service: " + instance.getInstanceId(), e);
        }
    }

    @Override
    public void deregister(ServiceInstance instance) throws RegistrationException {
        try {
            org.apache.curator.x.discovery.ServiceInstance<Void> curatorInstance =
                registeredInstances.get(instance.getInstanceId());

            if (curatorInstance != null) {
                serviceDiscovery.unregisterService(curatorInstance);
                registeredInstances.remove(instance.getInstanceId());
                logger.info("Service deregistered: {}", instance.getInstanceId());
            }
        } catch (Exception e) {
            throw new RegistrationException("Failed to deregister service: " + instance.getInstanceId(), e);
        }
    }

    @PreDestroy
    public void shutdown() {
        try {
            serviceDiscovery.close();
            logger.info("Zookeeper ServiceDiscovery closed");
        } catch (Exception e) {
            logger.error("Error closing ServiceDiscovery: {}", e.getMessage());
        }
    }
}
