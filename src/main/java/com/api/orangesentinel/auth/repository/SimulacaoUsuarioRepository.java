package com.api.orangesentinel.auth.repository;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Operações em massa sobre os usuários gerados pelo simulador. Usa JDBC em lote porque o simulador insere milhares
 * de linhas de uma vez; com um banco remoto (Supabase) uma ida ao banco por linha levaria minutos.
 */
@Repository
public class SimulacaoUsuarioRepository {

	private static final int TAMANHO_LOTE = 1000;

	private final JdbcTemplate jdbc;

	public SimulacaoUsuarioRepository(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	/** Reserva {@code n} ids da sequence em uma única consulta, para inserir em lote já com os ids. */
	public List<Long> reservarIds(int n) {
		return jdbc.queryForList("select nextval('usuario_id_seq') from generate_series(1, ?)", Long.class, n);
	}

	public void inserir(List<Object[]> linhas) {
		String sql = """
				insert into usuario (id, nome, cpf, email, senha_hash, role, ativo, simulado, criado_em)
				values (?, ?, ?, ?, ?, 'CLIENTE', true, true, ?)""";
		for (int i = 0; i < linhas.size(); i += TAMANHO_LOTE) {
			jdbc.batchUpdate(sql, new ArrayList<>(linhas.subList(i, Math.min(linhas.size(), i + TAMANHO_LOTE))));
		}
	}

	public boolean existemSimulados() {
		return Boolean.TRUE.equals(jdbc.queryForObject("select exists (select 1 from usuario where simulado)", Boolean.class));
	}

	public int removerSimulados() {
		return jdbc.update("delete from usuario where simulado");
	}

	public static Timestamp ts(java.time.Instant instante) {
		return Timestamp.from(instante);
	}

}
