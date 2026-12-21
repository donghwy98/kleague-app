package com.kleague.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(List<String> adminEmails) {

    public boolean isAdminEmail(String email) {
        return adminEmails != null && adminEmails.stream().anyMatch(admin -> admin.equalsIgnoreCase(email));
    }
}
