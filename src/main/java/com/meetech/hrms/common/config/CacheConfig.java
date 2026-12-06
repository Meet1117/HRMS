package com.meetech.hrms.common.config;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * In-memory caches for rarely changing master data (Coding Standards §18). Plain Spring – no cache
 * library. Each cache is evicted by the service that changes its data.
 */
@EnableCaching
@Configuration(proxyBeanMethods = false)
public class CacheConfig {

    /** Merged permissions per user id; cleared whenever roles or role permissions change. */
    public static final String USER_PERMISSIONS = "userPermissions";

    @Bean
    public CacheManager cacheManager() {
        ConcurrentMapCacheManager manager = new ConcurrentMapCacheManager(USER_PERMISSIONS);
        manager.setAllowNullValues(false);
        return manager;
    }
}
