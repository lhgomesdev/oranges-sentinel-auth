package com.api.orangesentinel.auth.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;

import com.api.orangesentinel.auth.config.JwtProperties;
import com.api.orangesentinel.auth.controller.JwksController;
import com.api.orangesentinel.auth.model.Role;
import com.api.orangesentinel.auth.model.Usuario;

class TokenServiceTest {

	@Test
	void tokenRs256EhValidadoApenasComAChavePublica() throws Exception {
		RSAKey chave = ChavesJwt.gerar();
		TokenService service = tokenService(chave);
		Usuario analista = usuario(7L, Role.ANALISTA);

		TokenService.TokenGerado gerado = service.gerar(analista);

		Jwt jwt = NimbusJwtDecoder.withPublicKey(chave.toRSAPublicKey()).build().decode(gerado.token());
		assertThat(jwt.getSubject()).isEqualTo("7");
		assertThat(jwt.getClaimAsString("iss")).isEqualTo("orangesentinel-auth");
		assertThat(jwt.getClaimAsString("nome")).isEqualTo("Ana Souza");
		assertThat(jwt.getClaimAsString("cpf")).isEqualTo("12345678901");
		assertThat(jwt.getClaimAsStringList(TokenService.CLAIM_ROLES)).containsExactly("ANALISTA");
		assertThat(jwt.getHeaders()).containsEntry("alg", "RS256").containsEntry("kid", chave.getKeyID());
	}

	@Test
	void tokenAssinadoPorOutraChaveEhRejeitado() throws Exception {
		String token = tokenService(ChavesJwt.gerar()).gerar(usuario(1L, Role.CLIENTE)).token();
		NimbusJwtDecoder outroDecoder = NimbusJwtDecoder.withPublicKey(ChavesJwt.gerar().toRSAPublicKey()).build();

		assertThatThrownBy(() -> outroDecoder.decode(token)).hasMessageContaining("Signed JWT rejected");
	}

	@Test
	void chaveCarregadaDoPemTemOMesmoKidDaGerada() throws Exception {
		RSAKey gerada = ChavesJwt.gerar();
		String pem = "-----BEGIN PRIVATE KEY-----\n"
				+ Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(gerada.toPrivateKey().getEncoded())
				+ "\n-----END PRIVATE KEY-----";

		assertThat(ChavesJwt.carregar(pem).getKeyID()).isEqualTo(gerada.getKeyID());
		// Variáveis de ambiente multilinha chegam com \n literal
		assertThat(ChavesJwt.carregar(pem.replace("\n", "\\n")).getKeyID()).isEqualTo(gerada.getKeyID());
	}

	@Test
	void pemInvalidoFalhaComMensagemClara() {
		assertThatThrownBy(() -> ChavesJwt.carregar("isto-nao-e-pem")).isInstanceOf(IllegalStateException.class)
			.hasMessageContaining("JWT_PRIVATE_KEY");
	}

	@Test
	@SuppressWarnings("unchecked")
	void jwksPublicaSomenteOsParametrosPublicos() {
		Map<String, Object> jwks = new JwksController(ChavesJwt.gerar()).jwks();

		List<Map<String, Object>> chaves = (List<Map<String, Object>>) jwks.get("keys");
		assertThat(chaves).hasSize(1);
		assertThat(chaves.get(0)).containsKeys("kty", "kid", "n", "e").doesNotContainKeys("d", "p", "q", "dp", "dq", "qi");
	}

	private static TokenService tokenService(RSAKey chave) {
		JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(chave)));
		return new TokenService(encoder, new JwtProperties(null, null, Duration.ofMinutes(5)), chave);
	}

	private static Usuario usuario(Long id, Role role) {
		Usuario usuario = new Usuario("Ana Souza", "12345678901", "ana@teste.dev", "hash", role);
		ReflectionTestUtils.setField(usuario, "id", id);
		return usuario;
	}

}
