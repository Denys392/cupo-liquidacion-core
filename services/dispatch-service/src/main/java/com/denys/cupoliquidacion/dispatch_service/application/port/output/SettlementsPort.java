package com.denys.cupoliquidacion.dispatch_service.application.port.output;

import java.util.UUID;

public interface SettlementsPort {
    boolean isSettled(UUID ledgerEntryId);
}
