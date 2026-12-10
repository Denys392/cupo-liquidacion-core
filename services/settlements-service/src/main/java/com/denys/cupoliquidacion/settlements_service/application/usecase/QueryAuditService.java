package com.denys.cupoliquidacion.settlements_service.application.usecase;

import com.denys.cupoliquidacion.settlements_service.application.port.input.QueryAuditUseCase;
import com.denys.cupoliquidacion.settlements_service.application.port.output.AuditQueryPort;
import com.denys.cupoliquidacion.settlements_service.domain.model.AuditFilter;
import com.denys.cupoliquidacion.settlements_service.domain.model.AuditPage;
import org.springframework.stereotype.Service;

@Service
public class QueryAuditService implements QueryAuditUseCase {
    private final AuditQueryPort port;
    public QueryAuditService(AuditQueryPort port) { this.port = port; }
    @Override public AuditPage query(AuditFilter f, int page, int size) { return port.find(f, page, size); }
}
