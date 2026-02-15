package com.example.common.registry;

import java.util.Objects;

public class ServiceInstance {
    private final String instanceId;
    private final String serviceName;
    private final String host;
    private final int port;
    private final long registrationTime;

    public ServiceInstance(String instanceId, String serviceName, String host, int port, long registrationTime) {
        this.instanceId = instanceId;
        this.serviceName = serviceName;
        this.host = host;
        this.port = port;
        this.registrationTime = registrationTime;
    }

    public String getInstanceId() {
        return instanceId;
    }

    public String getServiceName() {
        return serviceName;
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public long getRegistrationTime() {
        return registrationTime;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ServiceInstance that = (ServiceInstance) o;
        return port == that.port &&
               Objects.equals(instanceId, that.instanceId) &&
               Objects.equals(serviceName, that.serviceName) &&
               Objects.equals(host, that.host);
    }

    @Override
    public int hashCode() {
        return Objects.hash(instanceId, serviceName, host, port);
    }

    @Override
    public String toString() {
        return "ServiceInstance{" +
               "instanceId='" + instanceId + '\'' +
               ", serviceName='" + serviceName + '\'' +
               ", host='" + host + '\'' +
               ", port=" + port +
               ", registrationTime=" + registrationTime +
               '}';
    }
}
