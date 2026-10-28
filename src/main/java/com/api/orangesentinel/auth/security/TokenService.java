package com.api.orangesentinel.auth.security;

import java.time.Instant;
import java.util.List;

import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import com.nimbusds.jose.jwk.RSAKey;

import com.api.orangesentinel.auth.config.JwtProperties;
import com.api.orangesentinel.auth.model.Usuario;

@Service
public class TokenService {

	public static final String CLAIM_ROLES = "roles";

	private final JwtEncoder encoder;

	private final JwtProperties properties;

	private final RSAKey chave;

	public TokenService(JwtEncoder encoder, JwtProperties properties, RSAKey chave) {
		this.encoder = encoder;
		this.properties = properties;
		this.chave = chave;
	}

	public TokenGerado gerar(Usuario usuario) {
		Instant agora = Instant.now();
		Instant expiraEm = agora.plus(properties.expiracao());
		JwtClaimsSet claims = JwtClaimsSet.builder()
			.issuer(properties.issuer())
			.subject(usuario.getId().toString())
			.issuedAt(agora)
			.expiresAt(expiraEm)
			.claim("nome", usuario.getNome())
			.claim("cpf", usuario.getCpf())
			.claim(CLAIM_ROLES, List.of(usuario.getRole().name()))
			.build();
		JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).keyId(chave.getKeyID()).build();
		String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
		return new TokenGerado(token, expiraEm);
	}

	public record TokenGerado(String token, Instant expiraEm) {
	}

}
