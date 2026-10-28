package com.api.orangesentinel.auth.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Hidden;

import com.api.orangesentinel.auth.dto.UsuarioDtos.UsuarioResumo;
import com.api.orangesentinel.auth.service.UsuarioService;

/**
 * API entre serviços, protegida por {@code X-Internal-Key} (ver {@code InternalKeyFilter}).
 */
@Hidden
@RestController
@RequestMapping("/internal/usuarios")
public class InternalUsuarioController {

	private final UsuarioService service;

	public InternalUsuarioController(UsuarioService service) {
		this.service = service;
	}

	/** Nome e perfil de vários usuários de uma vez (ex.: titulares exibidos no ranking de risco). */
	@GetMapping
	public List<UsuarioResumo> resumos(@RequestParam List<Long> ids) {
		return service.buscarVarios(ids).stream().map(UsuarioResumo::of).toList();
	}

}
