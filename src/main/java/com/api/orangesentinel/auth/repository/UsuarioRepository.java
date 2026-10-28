package com.api.orangesentinel.auth.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.api.orangesentinel.auth.model.Role;
import com.api.orangesentinel.auth.model.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

	Optional<Usuario> findByEmailIgnoreCase(String email);

	boolean existsByEmailIgnoreCase(String email);

	boolean existsByCpf(String cpf);

	Page<Usuario> findByRole(Role role, Pageable pageable);

}
