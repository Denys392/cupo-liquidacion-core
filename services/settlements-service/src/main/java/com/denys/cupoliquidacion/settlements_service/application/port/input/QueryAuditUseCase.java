package com.denys.cupoliquidacion.settlements_service.application.port.input;

import com.denys.cupoliquidacion.settlements_service.domain.model.AuditFilter;
import com.denys.cupoliquidacion.settlements_service.domain.model.AuditPage;

public interface QueryAuditUseCase { AuditPage query(AuditFilter f, int page, int size); }
