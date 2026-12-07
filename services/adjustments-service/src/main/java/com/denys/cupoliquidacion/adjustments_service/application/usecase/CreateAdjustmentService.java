package com.denys.cupoliquidacion.adjustments_service.application.usecase;

import com.denys.cupoliquidacion.adjustments_service.application.port.input.CreateAdjustmentUseCase;
import com.denys.cupoliquidacion.adjustments_service.application.port.output.DispatchPort;
import com.denys.cupoliquidacion.adjustments_service.domain.enums.AdjustmentStatus;
import com.denys.cupoliquidacion.adjustments_service.domain.enums.AdjustmentType;
import com.denys.cupoliquidacion.adjustments_service.domain.exception.DispatchNotConfirmedException;
import com.denys.cupoliquidacion.adjustments_service.domain.exception.DispatchUnavailableException;
import com.denys.cupoliquidacion.adjustments_service.domain.exception.QuantityExceededException;
import com.denys.cupoliquidacion.adjustments_service.domain.model.Adjustment;
import com.denys.cupoliquidacion.adjustments_service.domain.model.AdjustmentItem;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class CreateAdjustmentService implements CreateAdjustmentUseCase {
    private final DispatchPort dispatches;
    private final AdjustmentWriter writer;
    public CreateAdjustmentService(DispatchPort d, AdjustmentWriter w) {
        this.dispatches = d; this.writer = w;
    }

    @Override
    public Adjustment create(UUID dispatchId, AdjustmentType type, String reason,
                             List<ItemInput> input, UUID actorId, String correlationId) {
        if (input.stream().map(ItemInput::dispatchItemId).distinct().count() != input.size())
            throw new IllegalArgumentException("Línea repetida");
        var d = dispatches.find(dispatchId).orElseThrow(DispatchNotConfirmedException::new);
        if (!"CONFIRMADO".equals(d.status())) throw new DispatchNotConfirmedException();

        Map<UUID, DispatchPort.Line> lines = d.items().stream()
            .collect(Collectors.toMap(DispatchPort.Line::id, l -> l));
        List<AdjustmentItem> items = input.stream().map(i -> {
            var l = lines.get(i.dispatchItemId());
            if (l == null) throw new QuantityExceededException();
            return new AdjustmentItem(UUID.randomUUID(), l.id(), l.productId(),
                i.quantity(), l.unitPrice());
        }).toList();

        var a = new Adjustment(UUID.randomUUID(), dispatchId, d.accountId(), type, reason,
            AdjustmentStatus.PENDIENTE, actorId, items, null);
        Map<UUID, BigDecimal> dispatched = lines.values().stream()
            .collect(Collectors.toMap(DispatchPort.Line::id, DispatchPort.Line::quantity));
        return writer.save(a, dispatched, correlationId);
    }
}
