package com.denys.cupoliquidacion.identity_service.infrastructure.adapter.output.persistence;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface UserJpaRepository extends JpaRepository<UserEntity, UUID> {
    @EntityGraph(attributePaths = "roles")
    Optional<UserEntity> findByUsername(String username);

    @Modifying
    @Query(value = """
        INSERT INTO user_roles (user_id, role_id, assigned_by)
        SELECT :userId, id, :userId FROM roles WHERE name = :role
        """, nativeQuery = true)
    void assignRole(@Param("userId") UUID userId, @Param("role") String role);

    boolean existsByUsernameOrEmail(String username, String email);

    @Modifying
    @Query(value = """
        INSERT INTO user_roles (user_id, role_id, assigned_by)
        SELECT :userId, id, :assignedBy FROM roles WHERE name = :role
        """, nativeQuery = true)
    void assignRoleBy(@Param("userId") UUID userId, @Param("role") String role,
                      @Param("assignedBy") UUID assignedBy);

    @Override
    @EntityGraph(attributePaths = "roles")
    Optional<UserEntity> findById(UUID id);
}
