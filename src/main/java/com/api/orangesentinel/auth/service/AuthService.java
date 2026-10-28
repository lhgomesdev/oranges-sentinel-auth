package com.api.orangesentinel.auth.service;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.api.orangesentinel.auth.client.BancoClient;
import com.api.orangesentinel.auth.dto.AuthDtos.LoginRequest;
import com.api.orangesentinel.auth.dto.AuthDtos.RegistroRequest;
import com.api.orangesentinel.auth.dto.AuthDtos.TokenResponse;
import com.api.orangesentinel.auth.dto.UsuarioDtos.UsuarioResponse;
import com.api.orangesentinel.auth.model.Role;
import com.api.orangesentinel.auth.model.Usuario;
import com.api.orangesentinel.auth.repository.UsuarioRepository;
import com.api.orangesentinel.auth.security.TokenService;

@Service
public class AuthService {

	private final UsuarioService usuarioService;

	private final UsuarioRepository usuarioRepository;

	private final BancoClient bancoClient;

	private final TokenService tokenService;

	private final PasswordEncoder passwordEncoder;

	public AuthService(UsuarioService usuarioService, UsuarioRepository usuarioRepository, BancoClient bancoClient,
			TokenService tokenService, PasswordEncoder passwordEncoder) {
		this.usuarioService = usuarioService;
		this.usuarioRepository = usuarioRepository;
		this.bancoClient = bancoClient;
		this.tokenService = tokenService;
		this.passwordEncoder = passwordEncoder;
	}

	/**
	 * Cadastro público de correntista: cria o usuário CLIENTE e pede ao banco a conta corrente inicial. A chamada ao
	 * banco fica fora da transação do usuário e não derruba o cadastro se falhar.
	 */
	public TokenResponse registrar(RegistroRequest req) {
		Usuario usuario = usuarioService.criar(req.nome(), req.cpf(), req.email(), req.senha(), Role.CLIENTE);
		bancoClient.abrirContaInicial(usuario);
		return token(usuario);
	}

	@Transactional(readOnly = true)
	public TokenResponse login(LoginRequest req) {
		Usuario usuario = usuarioRepository.findByEmailIgnoreCase(req.email().trim())
			.filter(u -> passwordEncoder.matches(req.senha(), u.getSenhaHash()))
			.filter(Usuario::isAtivo)
			.orElseThrow(() -> new BadCredentialsException("Credenciais inválidas"));
		return token(usuario);
	}

	private TokenResponse token(Usuario usuario) {
		TokenService.TokenGerado gerado = tokenService.gerar(usuario);
		return new TokenResponse(gerado.token(), "Bearer", gerado.expiraEm(), UsuarioResponse.of(usuario));
	}

}
