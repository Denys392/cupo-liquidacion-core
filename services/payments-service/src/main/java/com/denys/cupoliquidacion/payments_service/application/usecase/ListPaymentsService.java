package com.denys.cupoliquidacion.payments_service.application.usecase;

import com.denys.cupoliquidacion.payments_service.application.port.input.ListPaymentsUseCase;
import com.denys.cupoliquidacion.payments_service.application.port.output.PaymentRepositoryPort;
import com.denys.cupoliquidacion.payments_service.domain.enums.PaymentStatus;
import com.denys.cupoliquidacion.payments_service.domain.model.PageResult;
import com.denys.cupoliquidacion.payments_service.domain.model.Payment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ListPaymentsService implements ListPaymentsUseCase {
    private final PaymentRepositoryPort repo;
    public ListPaymentsService(PaymentRepositoryPort repo) { this.repo = repo; }
    @Override @Transactional(readOnly = true)
    public PageResult<Payment> list(UUID settlementId, PaymentStatus status, int page, int size) {
        return new PageResult<>(repo.list(settlementId, status, page, size), page, size,
            repo.count(settlementId, status));
    }
}
