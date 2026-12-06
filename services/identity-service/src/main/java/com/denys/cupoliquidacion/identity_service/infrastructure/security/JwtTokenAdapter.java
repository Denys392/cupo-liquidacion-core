package com.denys.cupoliquidacion.identity_service.infrastructure.security;

import com.denys.cupoliquidacion.identity_service.application.port.output.TokenPort;
import com.denys.cupoliquidacion.identity_service.domain.model.User;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class JwtTokenAdapter implements TokenPort {
    private final JwtEncoder encoder;

    public JwtTokenAdapter(JwtEncoder encoder) { this.encoder = encoder; }

    @Override
    public String generate(User user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .subject(user.id().toString())
            .claim("username", user.username())
            .claim("roles", user.roles().stream().map(Enum::name).toList())
            .issuedAt(now)
            .expiresAt(now.plusSeconds(900))
            .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
