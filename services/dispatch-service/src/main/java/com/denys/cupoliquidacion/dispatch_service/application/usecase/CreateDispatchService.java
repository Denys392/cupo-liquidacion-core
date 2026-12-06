package com.denys.cupoliquidacion.dispatch_service.application.usecase;

import com.denys.cupoliquidacion.dispatch_service.application.port.input.CreateDispatchUseCase;
import com.denys.cupoliquidacion.dispatch_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.dispatch_service.application.port.output.CatalogPort;
import com.denys.cupoliquidacion.dispatch_service.application.port.output.DispatchRepositoryPort;
import com.denys.cupoliquidacion.dispatch_service.domain.enums.DispatchStatus;
import com.denys.cupoliquidacion.dispatch_service.domain.exception.ProductUnavailableException;
import com.denys.cupoliquidacion.dispatch_service.domain.model.Dispatch;
import com.denys.cupoliquidacion.dispatch_service.domain.model.DispatchItem;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class CreateDispatchService implements CreateDispatchUseCase {
    private final DispatchRepositoryPort dispatches;
    private final CatalogPort catalog;
    private final AuditPort audit;

    public CreateDispatchService(DispatchRepositoryPort dispatches, CatalogPort catalog, AuditPort audit) {
        this.dispatches = dispatches;
        this.catalog = catalog;
        this.audit = audit;
    }

    @Override
    @Transactional
    public Dispatch create(UUID accountId, LocalDate date, List<ItemInput> input,
                           UUID actorId, String correlationId) {
        List<DispatchItem> items = input.stream().map(i -> {
            var p = catalog.find(i.productId())
                .filter(CatalogPort.ProductInfo::active)
                .orElseThrow(() -> new ProductUnavailableException(i.productId()));
            return new DispatchItem(UUID.randomUUID(), p.id(), p.code(), p.name(),
                i.quantity(), p.unitPrice());
        }).toList();

        var d = new Dispatch(UUID.randomUUID(),
            "D-" + System.currentTimeMillis(), accountId, actorId, date,
            DispatchStatus.PENDIENTE, items, null, null);
        dispatches.create(d);
        audit.record(correlationId, actorId, "CREATE_DISPATCH", d.id(), "SUCCESS", null);
        return d;
    }
}
