package com.denys.cupoliquidacion.accounts_service.application.port.input;

import com.denys.cupoliquidacion.accounts_service.domain.model.AuditFilter;
import com.denys.cupoliquidacion.accounts_service.domain.model.AuditPage;

public interface QueryAuditUseCase { AuditPage query(AuditFilter f, int page, int size); }
