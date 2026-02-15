package com.example.common.registry.zookeeper;

import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.retry.ExponentialBackoffRetry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ZookeeperConfig {

    private static final Logger logger = LoggerFactory.getLogger(ZookeeperConfig.class);

    @Value("${zookeeper.connection-string}")
    private String connectionString;

    @Value("${zookeeper.session-timeout-ms:60000}")
    private int sessionTimeout;

    @Value("${zookeeper.connection-timeout-ms:15000}")
    private int connectionTimeout;

    @Value("${zookeeper.retry.max-retries:3}")
    private int maxRetries;

    @Value("${zookeeper.retry.sleep-between-retries-ms:1000}")
    private int sleepBetweenRetries;

    @Bean
    public CuratorFramework curatorFramework() {
        ExponentialBackoffRetry retryPolicy = new ExponentialBackoffRetry(sleepBetweenRetries, maxRetries);

        CuratorFramework client = CuratorFrameworkFactory.builder()
            .connectString(connectionString)
            .sessionTimeoutMs(sessionTimeout)
            .connectionTimeoutMs(connectionTimeout)
            .retryPolicy(retryPolicy)
            .build();

        client.start();
        logger.info("Curator Framework started, connecting to Zookeeper at: {}", connectionString);

        return client;
    }
}
