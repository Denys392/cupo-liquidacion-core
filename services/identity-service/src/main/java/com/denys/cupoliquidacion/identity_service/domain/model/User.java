package com.denys.cupoliquidacion.identity_service.domain.model;

import com.denys.cupoliquidacion.identity_service.domain.enums.Role;

import java.util.Set;
import java.util.UUID;

public record User(
    UUID id,
    String username,
    String email,
    String passwordHash,
    boolean enabled,
    Set<Role> roles
) {
}
