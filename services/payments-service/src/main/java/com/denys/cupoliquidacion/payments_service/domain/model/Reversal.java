package com.denys.cupoliquidacion.payments_service.domain.model;

import com.denys.cupoliquidacion.payments_service.domain.enums.ReversalStatus;

import java.util.UUID;

public record Reversal(UUID id, UUID paymentId, String reason, UUID requestedBy,
                       ReversalStatus status, UUID ledgerEntryId) {}
