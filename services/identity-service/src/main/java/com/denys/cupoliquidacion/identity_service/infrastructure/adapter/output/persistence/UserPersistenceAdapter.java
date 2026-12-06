package com.denys.cupoliquidacion.identity_service.infrastructure.adapter.output.persistence;

import com.denys.cupoliquidacion.identity_service.application.port.output.UserRepositoryPort;
import com.denys.cupoliquidacion.identity_service.domain.model.User;
import org.springframework.stereotype.Repository;

import java.util.Optional;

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
}
