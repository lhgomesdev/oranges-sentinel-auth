package com.api.orangesentinel.auth.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;

import com.api.orangesentinel.auth.security.ChavesJwt;

@Configuration
public class JwtKeyConfig {

	private static final Logger log = LoggerFactory.getLogger(JwtKeyConfig.class);

	@Bean
	RSAKey jwtRsaKey(JwtProperties properties, Environment env) {
		if (properties.privateKey() == null || properties.privateKey().isBlank()) {
			if (env.acceptsProfiles(Profiles.of("prod"))) {
				throw new IllegalStateException("app.jwt.private-key (JWT_PRIVATE_KEY) é obrigatória em produção");
			}
			log.warn("JWT_PRIVATE_KEY ausente: usando par de chaves efêmero (os tokens deixam de valer ao reiniciar)");
			return ChavesJwt.gerar();
		}
		return ChavesJwt.carregar(properties.privateKey());
	}

	@Bean
	JwtEncoder jwtEncoder(RSAKey jwtRsaKey) {
		return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(jwtRsaKey)));
	}

	@Bean
	JwtDecoder jwtDecoder(RSAKey jwtRsaKey, JwtProperties properties) throws JOSEException {
		NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(jwtRsaKey.toRSAPublicKey()).build();
		decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.issuer()));
		return decoder;
	}

}
