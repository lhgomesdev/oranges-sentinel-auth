package com.api.orangesentinel.auth.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.api.orangesentinel.auth.dto.SimulacaoDtos.CriarSimuladosRequest;
import com.api.orangesentinel.auth.dto.SimulacaoDtos.UsuarioSimulado;
import com.api.orangesentinel.auth.exception.ConflitoException;
import com.api.orangesentinel.auth.repository.SimulacaoUsuarioRepository;

@Service
public class SimulacaoUsuarioService {

	private final SimulacaoUsuarioRepository repository;

	private final PasswordEncoder passwordEncoder;

	public SimulacaoUsuarioService(SimulacaoUsuarioRepository repository, PasswordEncoder passwordEncoder) {
		this.repository = repository;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional
	public List<Long> criar(CriarSimuladosRequest req) {
		if (repository.existemSimulados()) {
			throw new ConflitoException("Já existem usuários simulados. Remova-os antes de gerar novamente.");
		}
		List<UsuarioSimulado> usuarios = req.usuarios();
		List<Long> ids = repository.reservarIds(usuarios.size());
		String hash = passwordEncoder.encode(req.senha());
		List<Object[]> linhas = new ArrayList<>(usuarios.size());
		for (int i = 0; i < usuarios.size(); i++) {
			UsuarioSimulado u = usuarios.get(i);
			linhas.add(new Object[] { ids.get(i), u.nome(), u.cpf(), u.email(), hash,
					SimulacaoUsuarioRepository.ts(u.criadoEm()) });
		}
		repository.inserir(linhas);
		return ids;
	}

	@Transactional
	public int remover() {
		return repository.removerSimulados();
	}

}
