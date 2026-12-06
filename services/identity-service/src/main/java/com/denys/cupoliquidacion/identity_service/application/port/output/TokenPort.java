package com.denys.cupoliquidacion.identity_service.application.port.output;

import com.denys.cupoliquidacion.identity_service.domain.model.User;

public interface TokenPort {
    String generate(User user);
}
