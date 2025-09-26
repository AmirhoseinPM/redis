package com.example.redis_cluster.config;

import org.redisson.Redisson;
import org.redisson.api.NatMapper;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
import org.redisson.misc.RedisURI;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.List;

@Configuration
public class RedissonConfig {

    @Value("${spring.data.redis.password:none}")
    private String redisPassword;

    @Value("${spring.data.redis.sentinel.nodes:[]}")
    private List<String> sentinelNodes;

    @Value("${spring.data.redis.sentinel.master:mymaster}")
    private String masterName;

    @Value("${spring.data.redis.cluster.nodes:[]}")
    private List<String> redisNodes;

    @Value("${redisson.ssl.key-store:none}")
    private String keyStorePath;

    @Value("${redisson.ssl.key-store-password:none}")
    private String keyStorePassword;

    @Value("${redisson.ssl.trust-store:none}")
    private String trustStorePath;

    @Value("${redisson.ssl.trust-store-password:none}")
    private String trustStorePassword;

    @Bean(destroyMethod = "shutdown")
    public RedissonClient redissonPlain() {
        Config config = new Config();
        var cluster = config.useClusterServers();
        redisNodes.forEach(addr -> {
            if (!addr.startsWith("redis://")) {
                addr = "redis://" + addr;
            }
            try {
                cluster.addNodeAddress(addr);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        if (redisPassword != null && !redisPassword.isEmpty()) {
            cluster.setPassword(redisPassword);
        }
        // Add address mapping for internal Docker IPs to external IP
        cluster.setNatMapper(new NatMapper() {
            @Override
            public RedisURI map(RedisURI uri) {
                if (uri.getHost().startsWith("172.20.")) {
                    return new RedisURI(uri.getScheme(), "192.168.1.7", uri.getPort());
                }
                return uri;
            }
        });
        return Redisson.create(config);
    }

    @Bean(destroyMethod = "shutdown")
    @Profile("redis-mtls")
    public RedissonClient redissonMtls() {
        Config config = new Config();
        var cluster = config.useClusterServers();
        redisNodes.forEach(addr -> {
            if (!addr.startsWith("rediss://")) {
                addr = "rediss://" + addr;
            }
            try {
                cluster.addNodeAddress(addr);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        if (redisPassword != null && !redisPassword.isEmpty()) {
            cluster.setPassword(redisPassword);
        }

        // Convert keystore/truststore paths to URL
        URL keystoreUrl;
        URL truststoreUrl;
        try {
            if (!keyStorePath.startsWith("file:"))
                keyStorePath = "file:" + keyStorePath;
            keystoreUrl = new URL(keyStorePath);
            if (!trustStorePath.startsWith("file:"))
                trustStorePath = "file:" + trustStorePath;
            truststoreUrl = new URL("file:" + trustStorePath);
        } catch (MalformedURLException e) {
            throw new RuntimeException(e);
        }

        cluster.setSslEnableEndpointIdentification(true)
                .setSslKeystore(keystoreUrl)
                .setSslKeystorePassword(keyStorePassword)
                .setSslTruststore(truststoreUrl)
                .setSslTruststorePassword(trustStorePassword);

        return Redisson.create(config);
    }


    // ===== Plain sentinel profile =====
    @Bean(destroyMethod = "shutdown")
    @Profile("redis-sentinel-plain")
    public RedissonClient redissonSentinelPlain() {
        Config config = new Config();
        var sentinelConfig = config.useSentinelServers();
        sentinelConfig.setMasterName(masterName);
        sentinelNodes.forEach(sentinelConfig::addSentinelAddress);
        if (redisPassword != null && !redisPassword.isEmpty()) {
            sentinelConfig.setPassword(redisPassword);
        }
        return Redisson.create(config);
    }

    // ===== mTLS sentinel profile =====
    @Bean(destroyMethod = "shutdown")
    @Profile("redis-sentinel-mtls")
    public RedissonClient redissonSentinelMtls() {
        Config config = new Config();
        var sentinelConfig = config.useSentinelServers();
        sentinelConfig.setMasterName(masterName);
        sentinelNodes.forEach(sentinelConfig::addSentinelAddress);
        if (redisPassword != null && !redisPassword.isEmpty()) {
            sentinelConfig.setPassword(redisPassword);
        }
        // Convert keystore/truststore paths to URL
        URL keystoreUrl;
        URL truststoreUrl;
        try {
            if (!keyStorePath.startsWith("file:"))
                keyStorePath = "file:" + keyStorePath;
            keystoreUrl = new URL(keyStorePath);
            if (!trustStorePath.startsWith("file:"))
                trustStorePath = "file:" + trustStorePath;
            truststoreUrl = new URL("file:" + trustStorePath);
        } catch (MalformedURLException e) {
            throw new RuntimeException(e);
        }
        // TLS / mTLS
        sentinelConfig.setSslEnableEndpointIdentification(true)
                .setSslKeystore(keystoreUrl)
                .setSslKeystorePassword(keyStorePassword)
                .setSslTruststore(truststoreUrl)
                .setSslTruststorePassword(trustStorePassword);

        return Redisson.create(config);
    }
}
