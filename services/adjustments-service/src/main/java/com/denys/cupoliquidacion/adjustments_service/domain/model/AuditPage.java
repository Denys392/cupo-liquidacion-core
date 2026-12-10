package com.denys.cupoliquidacion.adjustments_service.domain.model;

import java.util.List;

public record AuditPage(List<AuditRecord> content, long total) {}
