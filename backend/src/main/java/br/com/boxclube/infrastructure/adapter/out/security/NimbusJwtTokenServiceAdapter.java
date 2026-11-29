package br.com.boxclube.infrastructure.adapter.out.security;

import br.com.boxclube.application.port.out.TokenServicePort;
import br.com.boxclube.domain.model.User;
import br.com.boxclube.infrastructure.config.JwtProperties;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;

@Component
public class NimbusJwtTokenServiceAdapter implements TokenServicePort {

	private final JwtEncoder jwtEncoder;
	private final JwtProperties properties;
	private final Clock clock;

	public NimbusJwtTokenServiceAdapter(JwtEncoder jwtEncoder, JwtProperties properties, Clock clock) {
		this.jwtEncoder = jwtEncoder;
		this.properties = properties;
		this.clock = clock;
	}

	@Override
	public IssuedToken generateToken(User user) {
		Instant now = clock.instant();
		Instant expiresAt = now.plusSeconds(properties.expirationSeconds());
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer(properties.issuer())
				.issuedAt(now)
				.expiresAt(expiresAt)
				.subject(user.id().toString())
				.claim("email", user.email())
				.claim("name", user.name())
				.build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
		return new IssuedToken(token, properties.expirationSeconds());
	}
}
