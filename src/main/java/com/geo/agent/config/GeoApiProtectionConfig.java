package com.geo.agent.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.geo.agent.redis.RedisWindowRateLimiter;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

@Configuration
@EnableConfigurationProperties(GeoApiProtectionProperties.class)
public class GeoApiProtectionConfig {

    @Bean
    public FilterRegistrationBean<GeoApiProtectionFilter> geoApiProtectionFilter(
            GeoApiProtectionProperties properties,
            ObjectMapper objectMapper,
            ObjectProvider<RedisWindowRateLimiter> redisWindowRateLimiter) {
        FilterRegistrationBean<GeoApiProtectionFilter> reg = new FilterRegistrationBean<>();
        reg.setFilter(new GeoApiProtectionFilter(
                properties, objectMapper, redisWindowRateLimiter.getIfAvailable()));
        reg.addUrlPatterns("/api/geo/*");
        reg.setOrder(Ordered.HIGHEST_PRECEDENCE + 20);
        return reg;
    }
}
