package com.denys.cupoliquidacion.settlements_service.application.port.output;

import com.denys.cupoliquidacion.settlements_service.domain.model.AuditFilter;
import com.denys.cupoliquidacion.settlements_service.domain.model.AuditPage;

public interface AuditQueryPort { AuditPage find(AuditFilter f, int page, int size); }
