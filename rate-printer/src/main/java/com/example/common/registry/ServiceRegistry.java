package com.example.common.registry;

public interface ServiceRegistry {
    void register(ServiceInstance instance) throws RegistrationException;

    void deregister(ServiceInstance instance) throws RegistrationException;
}
