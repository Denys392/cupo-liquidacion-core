package com.denys.cupoliquidacion.identity_service.infrastructure.adapter.output.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "roles")
public class RoleEntity {
    @Id
    private UUID id;
    private String name;
    private String description;

    public String getName() {
        return name;
    }
}
