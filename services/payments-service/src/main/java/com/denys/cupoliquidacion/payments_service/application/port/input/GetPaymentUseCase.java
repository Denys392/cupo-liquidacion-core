package com.denys.cupoliquidacion.payments_service.application.port.input;

import com.denys.cupoliquidacion.payments_service.domain.model.Payment;

import java.util.Optional;
import java.util.UUID;

public interface GetPaymentUseCase { Optional<Payment> find(UUID id); }
