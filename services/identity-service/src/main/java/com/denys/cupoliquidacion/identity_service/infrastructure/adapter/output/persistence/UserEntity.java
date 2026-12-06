package com.denys.cupoliquidacion.identity_service.infrastructure.adapter.output.persistence;
import com.denys.cupoliquidacion.identity_service.domain.enums.Role;
import com.denys.cupoliquidacion.identity_service.domain.model.User;
import jakarta.persistence.*;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Entity
@Table(name = "users")
public class UserEntity {
    @Id
    private UUID id;
    private String username;
    private String email;
    @Column(name = "password_hash")
    private String passwordHash;
    private boolean enabled;

    @ManyToMany
    @JoinTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"),
    inverseJoinColumns = @JoinColumn(name = "role_id"))
    private Set<RoleEntity> roles = new HashSet<>();

    protected UserEntity() {}

    public UserEntity(UUID id, String username, String email, String passwordHash){
        this.id = id;
        this.username = username;
        this.email = email;
        this.passwordHash = passwordHash;
        this.enabled = true;
    }

    User toDomain() {
        return new User(id, username, email, passwordHash, enabled,
            roles.stream().map(r -> Role.valueOf(r.getName())).collect(Collectors.toSet()));
    }
}

