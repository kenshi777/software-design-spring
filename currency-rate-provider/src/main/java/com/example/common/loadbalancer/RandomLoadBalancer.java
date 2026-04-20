package com.example.common.loadbalancer;

import com.example.common.registry.ServiceInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Random;

@Component("randomLoadBalancer")
public class RandomLoadBalancer implements LoadBalancer {

    private final Random random;

    @Autowired
    public RandomLoadBalancer(Random random) {
        this.random = random;
    }

    @Override
    public ServiceInstance selectInstance(List<ServiceInstance> instances) {
        if (instances == null || instances.isEmpty()) {
            return null;
        }

        int index = random.nextInt(instances.size());
        return instances.get(index);
    }
}
