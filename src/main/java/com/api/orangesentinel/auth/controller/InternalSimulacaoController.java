package com.api.orangesentinel.auth.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;

import com.api.orangesentinel.auth.dto.SimulacaoDtos.CriarSimuladosRequest;
import com.api.orangesentinel.auth.dto.SimulacaoDtos.CriarSimuladosResponse;
import com.api.orangesentinel.auth.service.SimulacaoUsuarioService;

/**
 * API entre serviços usada pelo simulador do motor (protegida por {@code X-Internal-Key}).
 */
@Hidden
@RestController
@RequestMapping("/internal/usuarios/simulados")
public class InternalSimulacaoController {

	private final SimulacaoUsuarioService service;

	public InternalSimulacaoController(SimulacaoUsuarioService service) {
		this.service = service;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public CriarSimuladosResponse criar(@Valid @RequestBody CriarSimuladosRequest req) {
		return new CriarSimuladosResponse(service.criar(req));
	}

	@DeleteMapping
	public Map<String, Integer> remover() {
		return Map.of("removidos", service.remover());
	}

}
