package com.example.common.registry;

import java.util.List;

public interface ServiceDiscovery {
    List<ServiceInstance> discoverInstances(String serviceName) throws DiscoveryException;

    void addServiceChangeListener(String serviceName, ServiceChangeListener listener);

    void removeServiceChangeListener(String serviceName, ServiceChangeListener listener);
}
