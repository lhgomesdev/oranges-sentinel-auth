package com.api.orangesentinel.auth.dto;

import java.time.Instant;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/**
 * Contrato da API interna usada pelo simulador do motor para criar clientes sintéticos.
 */
public final class SimulacaoDtos {

	private SimulacaoDtos() {
	}

	public record UsuarioSimulado(@NotBlank String nome, @NotBlank String cpf, @NotBlank String email,
			@NotNull Instant criadoEm) {
	}

	/** @param senha senha comum a todos os usuários simulados (hash calculado uma única vez) */
	public record CriarSimuladosRequest(@NotBlank String senha, @NotEmpty List<@Valid UsuarioSimulado> usuarios) {
	}

	/** Ids na mesma ordem dos usuários enviados. */
	public record CriarSimuladosResponse(List<Long> ids) {
	}

}
