package com.api.orangesentinel.auth.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param privateKey chave privada RSA em PEM (PKCS#8); vazia só é aceita fora de produção
 * @param issuer valor da claim {@code iss}; banco e motor validam o mesmo valor
 */
@ConfigurationProperties("app.jwt")
public record JwtProperties(String privateKey, String issuer, Duration expiracao) {

	public JwtProperties {
		if (issuer == null || issuer.isBlank()) {
			issuer = "orangesentinel-auth";
		}
		if (expiracao == null) {
			expiracao = Duration.ofHours(8);
		}
	}

}
