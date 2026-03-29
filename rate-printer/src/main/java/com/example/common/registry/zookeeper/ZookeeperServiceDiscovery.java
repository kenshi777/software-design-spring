package com.example.common.registry.zookeeper;

import com.example.common.registry.DiscoveryException;
import com.example.common.registry.ServiceChangeListener;
import com.example.common.registry.ServiceInstance;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.x.discovery.ServiceCache;
import org.apache.curator.x.discovery.ServiceDiscovery;
import org.apache.curator.x.discovery.ServiceDiscoveryBuilder;
import org.apache.curator.x.discovery.details.JsonInstanceSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PreDestroy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Component
public class ZookeeperServiceDiscovery implements com.example.common.registry.ServiceDiscovery {

    private static final Logger logger = LoggerFactory.getLogger(ZookeeperServiceDiscovery.class);

    private final CuratorFramework curatorFramework;
    private ServiceDiscovery<Void> serviceDiscovery;
    private final Map<String, ServiceCache<Void>> serviceCaches;
    private final Map<String, List<ServiceChangeListener>> listeners;

    @Value("${zookeeper.base-path:/services}")
    private String basePath;

    @Autowired
    public ZookeeperServiceDiscovery(CuratorFramework curatorFramework) {
        this.curatorFramework = curatorFramework;
        this.serviceCaches = new ConcurrentHashMap<>();
        this.listeners = new ConcurrentHashMap<>();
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
            logger.info("Zookeeper ServiceDiscovery (consumer) started with base path: {}", basePath);
        } catch (Exception e) {
            throw new RuntimeException("Failed to start ServiceDiscovery", e);
        }
    }

    @Override
    public List<ServiceInstance> discoverInstances(String serviceName) throws DiscoveryException {
        try {
            ServiceCache<Void> cache = getOrCreateServiceCache(serviceName);

            List<org.apache.curator.x.discovery.ServiceInstance<Void>> curatorInstances =
                cache.getInstances();

            return curatorInstances.stream()
                .map(this::convertToServiceInstance)
                .collect(Collectors.toList());

        } catch (Exception e) {
            throw new DiscoveryException("Failed to discover instances for service: " + serviceName, e);
        }
    }

    @Override
    public void addServiceChangeListener(String serviceName, ServiceChangeListener listener) {
        listeners.computeIfAbsent(serviceName, k -> new ArrayList<>()).add(listener);

        try {
            getOrCreateServiceCache(serviceName);
        } catch (Exception e) {
            logger.error("Failed to create service cache for: {} - {}", serviceName, e.getMessage());
        }
    }

    @Override
    public void removeServiceChangeListener(String serviceName, ServiceChangeListener listener) {
        List<ServiceChangeListener> serviceListeners = listeners.get(serviceName);
        if (serviceListeners != null) {
            serviceListeners.remove(listener);
        }
    }

    private ServiceCache<Void> getOrCreateServiceCache(String serviceName) throws Exception {
        return serviceCaches.computeIfAbsent(serviceName, name -> {
            try {
                ServiceCache<Void> cache = serviceDiscovery.serviceCacheBuilder()
                    .name(name)
                    .build();

                cache.addListener(new org.apache.curator.x.discovery.details.ServiceCacheListener() {
                    @Override
                    public void cacheChanged() {
                        notifyListeners(name);
                    }

                    @Override
                    public void stateChanged(org.apache.curator.framework.CuratorFramework client,
                                           org.apache.curator.framework.state.ConnectionState newState) {
                        logger.info("Connection state changed to: {} for service: {}", newState, name);
                    }
                });

                cache.start();
                logger.info("Service cache started for: {}", name);
                return cache;

            } catch (Exception e) {
                throw new RuntimeException("Failed to create service cache for: " + name, e);
            }
        });
    }

    private void notifyListeners(String serviceName) {
        List<ServiceChangeListener> serviceListeners = listeners.get(serviceName);
        if (serviceListeners != null && !serviceListeners.isEmpty()) {
            try {
                List<ServiceInstance> instances = discoverInstances(serviceName);
                for (ServiceChangeListener listener : serviceListeners) {
                    listener.onServiceChanged(serviceName, instances);
                }
            } catch (DiscoveryException e) {
                logger.error("Failed to discover instances for notification: {}", e.getMessage());
            }
        }
    }

    private ServiceInstance convertToServiceInstance(
            org.apache.curator.x.discovery.ServiceInstance<Void> curatorInstance) {
        return new ServiceInstance(
            curatorInstance.getId(),
            curatorInstance.getName(),
            curatorInstance.getAddress(),
            curatorInstance.getPort(),
            curatorInstance.getRegistrationTimeUTC()
        );
    }

    @PreDestroy
    public void shutdown() {
        try {
            for (ServiceCache<Void> cache : serviceCaches.values()) {
                cache.close();
            }
            serviceCaches.clear();

            serviceDiscovery.close();
            logger.info("Zookeeper ServiceDiscovery (consumer) closed");
        } catch (Exception e) {
            logger.error("Error closing ServiceDiscovery: {}", e.getMessage());
        }
    }
}
