package com.api.orangesentinel.auth.exception;

/**
 * Conflito com o estado atual do recurso (duplicidade). Mapeada para HTTP 409.
 */
public class ConflitoException extends RuntimeException {

	public ConflitoException(String mensagem) {
		super(mensagem);
	}

}
