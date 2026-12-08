package com.denys.cupoliquidacion.payments_service.application.usecase;

import com.denys.cupoliquidacion.payments_service.application.port.input.GetPaymentUseCase;
import com.denys.cupoliquidacion.payments_service.application.port.output.PaymentRepositoryPort;
import com.denys.cupoliquidacion.payments_service.domain.model.Payment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
public class GetPaymentService implements GetPaymentUseCase {
    private final PaymentRepositoryPort repo;
    public GetPaymentService(PaymentRepositoryPort repo) { this.repo = repo; }
    @Override @Transactional(readOnly = true)
    public Optional<Payment> find(UUID id) { return repo.findById(id); }
}
