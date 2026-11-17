package com.api.orangesentinel.auth.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.api.orangesentinel.auth.dto.UsuarioDtos.AlterarUsuarioRequest;
import com.api.orangesentinel.auth.dto.UsuarioDtos.AtualizarPerfilRequest;
import com.api.orangesentinel.auth.exception.ConflitoException;
import com.api.orangesentinel.auth.exception.RecursoNaoEncontradoException;
import com.api.orangesentinel.auth.model.Role;
import com.api.orangesentinel.auth.model.Usuario;
import com.api.orangesentinel.auth.repository.UsuarioRepository;

@Service
public class UsuarioService {

	private final UsuarioRepository repository;

	private final PasswordEncoder passwordEncoder;

	public UsuarioService(UsuarioRepository repository, PasswordEncoder passwordEncoder) {
		this.repository = repository;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional
	public Usuario criar(String nome, String cpf, String email, String senha, Role role) {
		if (repository.existsByCpf(cpf)) {
			throw new ConflitoException("CPF já cadastrado");
		}
		if (repository.existsByEmailIgnoreCase(email)) {
			throw new ConflitoException("E-mail já cadastrado");
		}
		return repository.save(new Usuario(nome.trim(), cpf, email.trim().toLowerCase(),
				passwordEncoder.encode(senha), role));
	}

	@Transactional(readOnly = true)
	public Usuario buscar(Long id) {
		return repository.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Usuário", id));
	}

	@Transactional(readOnly = true)
	public List<Usuario> buscarVarios(List<Long> ids) {
		return repository.findAllById(ids);
	}

	@Transactional
	public Usuario atualizarPerfil(Long id, AtualizarPerfilRequest req) {
		Usuario usuario = buscar(id);
		String email = req.email().trim().toLowerCase();
		if (!email.equals(usuario.getEmail()) && repository.existsByEmailIgnoreCase(email)) {
			throw new ConflitoException("E-mail já cadastrado");
		}
		usuario.setNome(req.nome().trim());
		usuario.setEmail(email);
		if (req.novaSenha() != null && !req.novaSenha().isBlank()) {
			usuario.setSenhaHash(passwordEncoder.encode(req.novaSenha()));
		}
		return usuario;
	}

	@Transactional(readOnly = true)
	public Page<Usuario> listar(Role role, Pageable pageable) {
		return role == null ? repository.findAll(pageable) : repository.findByRole(role, pageable);
	}

	/**
	 * Altera perfil e/ou situação de um usuário. O admin não pode desativar a própria conta nem tirar dela o perfil
	 * ADMIN: ficaria sem acesso ao painel.
	 */
	@Transactional
	public Usuario alterar(Long id, AlterarUsuarioRequest req, Long autorId) {
		boolean removeProprioAcesso = (req.ativo() != null && !req.ativo())
				|| (req.role() != null && req.role() != Role.ADMIN);
		if (id.equals(autorId) && removeProprioAcesso) {
			throw new ConflitoException("Você não pode desativar nem remover o perfil de administrador da sua própria conta");
		}
		Usuario usuario = buscar(id);
		if (req.role() != null) {
			usuario.setRole(req.role());
		}
		if (req.ativo() != null) {
			usuario.setAtivo(req.ativo());
		}
		return usuario;
	}

}
