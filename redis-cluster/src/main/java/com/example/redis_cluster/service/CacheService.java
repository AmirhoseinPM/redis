package com.example.redis_cluster.service;

import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;

@Service
public class CacheService {

    private final RedissonClient redissonClient;

    public CacheService(RedissonClient redissonClient) {
        this.redissonClient = redissonClient;
    }

    public void save(String key, String value) {
        RBucket<String> bucket = redissonClient.getBucket(key);
        bucket.set(value);
    }

    public String get(String key) {
        RBucket<String> bucket = redissonClient.getBucket(key);
        return bucket.get();
    }

    public void lockExample(String lockKey) {
        var lock = redissonClient.getLock(lockKey);
        lock.lock();
        try {
            // عملیات حساس
        } finally {
            lock.unlock();
        }
    }
}
