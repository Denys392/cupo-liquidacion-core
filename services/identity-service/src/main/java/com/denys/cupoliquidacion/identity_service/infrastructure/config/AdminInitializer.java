package com.denys.cupoliquidacion.identity_service.infrastructure.config;

import com.denys.cupoliquidacion.identity_service.domain.enums.Role;
import com.denys.cupoliquidacion.identity_service.infrastructure.adapter.output.persistence.UserEntity;
import com.denys.cupoliquidacion.identity_service.infrastructure.adapter.output.persistence.UserJpaRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

@Configuration
public class AdminInitializer {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    ApplicationRunner createAdmin(UserJpaRepository users, PasswordEncoder encoder,
                                  TransactionTemplate tx,
                                  @Value("${ADMIN_PASSWORD:Admin_local_123}") String password) {
        return args -> tx.executeWithoutResult(status -> {
            if (users.findByUsername("admin").isPresent()) return;
            UUID id = UUID.randomUUID();
            users.saveAndFlush(new UserEntity(id, "admin", "admin@santelmo.test",
                encoder.encode(password)));
            users.assignRole(id, Role.ADMIN.name());
        });
    }
}
