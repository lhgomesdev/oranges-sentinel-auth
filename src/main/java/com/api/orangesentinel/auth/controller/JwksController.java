package com.api.orangesentinel.auth.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Publica a chave pública que banco e motor usam para validar os tokens (nunca expõe a privada).
 */
@RestController
@SecurityRequirements
@Tag(name = "Chaves públicas")
public class JwksController {

	private final RSAKey chave;

	public JwksController(RSAKey chave) {
		this.chave = chave;
	}

	@GetMapping("/.well-known/jwks.json")
	public Map<String, Object> jwks() {
		return new JWKSet(chave.toPublicJWK()).toJSONObject();
	}

}
