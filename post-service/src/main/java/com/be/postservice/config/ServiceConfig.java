package com.be.postservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration for external service URLs.
 * Uses Eureka service names for service discovery.
 */
@Configuration
@ConfigurationProperties(prefix = "services")
public class ServiceConfig {

    private String userServiceName = "user-service";

    public String getUserServiceUrl() {
        return "http://" + userServiceName;
    }

    public String getUserServiceName() {
        return userServiceName;
    }

    public void setUserServiceName(String userServiceName) {
        this.userServiceName = userServiceName;
    }
}
