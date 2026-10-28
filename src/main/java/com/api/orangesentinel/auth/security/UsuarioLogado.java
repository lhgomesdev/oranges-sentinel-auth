package com.api.orangesentinel.auth.security;

import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Extrai os dados do usuário autenticado a partir do JWT.
 */
public final class UsuarioLogado {

	private UsuarioLogado() {
	}

	public static Long id(Jwt jwt) {
		return Long.valueOf(jwt.getSubject());
	}

}
