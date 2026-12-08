package com.denys.cupoliquidacion.settlements_service.domain.model;

import com.denys.cupoliquidacion.settlements_service.domain.enums.SourceType;

import java.math.BigDecimal;
import java.util.UUID;

public record SettlementItem(UUID id, UUID ledgerEntryId, SourceType sourceType,
                             UUID sourceId, BigDecimal amount) {}
