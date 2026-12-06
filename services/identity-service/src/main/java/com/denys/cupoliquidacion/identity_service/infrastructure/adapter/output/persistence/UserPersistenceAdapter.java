package com.denys.cupoliquidacion.identity_service.infrastructure.adapter.output.persistence;

import com.denys.cupoliquidacion.identity_service.application.port.output.UserRepositoryPort;
import com.denys.cupoliquidacion.identity_service.domain.model.User;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public class UserPersistenceAdapter implements UserRepositoryPort {
    private final UserJpaRepository repository;

    public UserPersistenceAdapter(UserJpaRepository repository){
        this.repository = repository;
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return repository.findByUsername(username).map(UserEntity::toDomain);
    }

    @Override
    public boolean exists(String username, String email) {
        return repository.existsByUsernameOrEmail(username, email);
    }

    @Override
    public void create(User user, UUID assignedBy) {
        repository.saveAndFlush(new UserEntity(user.id(), user.username(),
            user.email(), user.passwordHash()));
        user.roles().forEach(r -> repository.assignRoleBy(user.id(), r.name(), assignedBy));
    }

    @Override
    public Optional<User> findById(UUID id) {
        return repository.findById(id).map(UserEntity::toDomain);
    }
}
