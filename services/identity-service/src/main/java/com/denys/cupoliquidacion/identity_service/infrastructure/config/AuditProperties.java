package com.denys.cupoliquidacion.identity_service.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;

@ConfigurationProperties(prefix = "audit")
public record AuditProperties(Map<String, String> sources) {}
