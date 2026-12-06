package com.denys.cupoliquidacion.dispatch_service.application.usecase;

import com.denys.cupoliquidacion.dispatch_service.application.port.input.ConfirmDispatchUseCase;
import com.denys.cupoliquidacion.dispatch_service.application.port.output.DispatchRepositoryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

@Service
public class RecoverDispatchesService {
    private final DispatchRepositoryPort dispatches;
    private final ConfirmDispatchUseCase confirm;

    public RecoverDispatchesService(DispatchRepositoryPort d, ConfirmDispatchUseCase c) {
        this.dispatches = d; this.confirm = c;
    }

    private static final Logger log = LoggerFactory.getLogger(RecoverDispatchesService.class);

    public int recover() {
        int done = 0;
        for (UUID id : dispatches.findStuck(Duration.ofMinutes(2))) {
            try {
                confirm.confirm(id, null, UUID.randomUUID().toString());
                done++;
                log.info("Despacho {} recuperado", id);
            } catch (RuntimeException e) {
                log.warn("No se pudo recuperar el despacho {}: {}", id, e.toString());
            }
        }
        return done;
    }
}
