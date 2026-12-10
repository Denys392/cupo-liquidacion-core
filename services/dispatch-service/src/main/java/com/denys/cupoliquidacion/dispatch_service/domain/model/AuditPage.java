package com.denys.cupoliquidacion.dispatch_service.domain.model;

import java.util.List;

public record AuditPage(List<AuditRecord> content, long total) {}
