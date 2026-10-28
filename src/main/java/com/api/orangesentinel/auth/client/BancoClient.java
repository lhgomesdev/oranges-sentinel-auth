package com.api.orangesentinel.auth.client;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.api.orangesentinel.auth.model.Usuario;
import com.api.orangesentinel.auth.security.InternalKeyFilter;

/**
 * Cliente da API interna do serviço banco. A abertura da conta inicial é "melhor esforço": se o banco estiver fora
 * do ar (ou hibernando), o cadastro do usuário não falha e a conta pode ser aberta depois em {@code POST /api/contas}.
 */
@Component
public class BancoClient {

	private static final Logger log = LoggerFactory.getLogger(BancoClient.class);

	private final RestClient client;

	public BancoClient(@Value("${app.banco.url:}") String url, @Value("${app.internal.chave:}") String chave,
			@Value("${app.banco.timeout:PT10S}") Duration timeout) {
		if (url.isBlank()) {
			this.client = null;
			return;
		}
		JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
				HttpClient.newBuilder().connectTimeout(timeout).build());
		factory.setReadTimeout(timeout);
		this.client = RestClient.builder()
			.baseUrl(url)
			.requestFactory(factory)
			.defaultHeader(InternalKeyFilter.HEADER, chave)
			.build();
	}

	/** @return {@code true} se a conta corrente inicial foi aberta */
	public boolean abrirContaInicial(Usuario usuario) {
		if (client == null) {
			log.warn("app.banco.url não configurada: conta inicial do usuário {} não foi aberta", usuario.getId());
			return false;
		}
		try {
			client.post()
				.uri("/internal/contas/inicial")
				.body(Map.of("usuarioId", usuario.getId(), "titular", usuario.getNome(), "cpf", usuario.getCpf()))
				.retrieve()
				.toBodilessEntity();
			return true;
		}
		catch (RuntimeException e) {
			log.warn("Falha ao abrir a conta inicial do usuário {} no banco: {}", usuario.getId(), e.getMessage());
			return false;
		}
	}

}
