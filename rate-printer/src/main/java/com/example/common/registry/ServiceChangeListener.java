package com.example.common.registry;

import java.util.List;

@FunctionalInterface
public interface ServiceChangeListener {
    void onServiceChanged(String serviceName, List<ServiceInstance> instances);
}
