package com.example.common.loadbalancer;

import com.example.common.registry.ServiceInstance;
import java.util.List;

public interface LoadBalancer {
    ServiceInstance selectInstance(List<ServiceInstance> instances);
}
