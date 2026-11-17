package com.api.orangesentinel.auth.integracao;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.concurrent.ThreadLocalRandom;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.jayway.jsonpath.JsonPath;

/**
 * Sobe o serviço completo contra um PostgreSQL real (Testcontainers); ignorado quando não há Docker.
 */
@SpringBootTest(properties = { "app.banco.url=", "app.internal.chave=chave-de-teste", "app.admin.senha=admin123" })
@AutoConfigureMockMvc
@Import(AuthIntegracaoTest.Containers.class)
@Testcontainers(disabledWithoutDocker = true)
class AuthIntegracaoTest {

	private static final String ADMIN_EMAIL = "admin@orangesentinel.dev";

	@Autowired
	MockMvc mvc;

	@TestConfiguration(proxyBeanMethods = false)
	static class Containers {

		@Bean
		@ServiceConnection
		PostgreSQLContainer postgres() {
			return new PostgreSQLContainer("postgres:17-alpine");
		}

	}

	@Test
	void registroLoginEPerfilDoUsuario() throws Exception {
		String email = "maria." + ThreadLocalRandom.current().nextInt(1_000_000) + "@teste.dev";
		String registro = """
				{"nome":"Maria Silva","cpf":"%s","email":"%s","senha":"senha123"}""".formatted(cpfAleatorio(), email);
		mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content(registro))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.tipo").value("Bearer"))
			.andExpect(jsonPath("$.usuario.role").value("CLIENTE"))
			.andExpect(jsonPath("$.usuario.cpf").value(org.hamcrest.Matchers.startsWith("***.")));

		String token = login(email, "senha123");
		mvc.perform(autenticado(get("/api/usuarios/me"), token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.email").value(email));
	}

	@Test
	void senhaErradaRetorna401() throws Exception {
		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"email":"%s","senha":"errada"}""".formatted(ADMIN_EMAIL))).andExpect(status().isUnauthorized());
	}

	@Test
	void cpfOuEmailDuplicadoRetorna409() throws Exception {
		String corpo = """
				{"nome":"Joao","cpf":"%s","email":"joao.dup@teste.dev","senha":"senha123"}""".formatted(cpfAleatorio());
		mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content(corpo))
			.andExpect(status().isCreated());
		mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content(corpo))
			.andExpect(status().isConflict());
	}

	@Test
	void jwksEhPublicoEExpoeSomenteChavePublica() throws Exception {
		mvc.perform(get("/.well-known/jwks.json"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.keys[0].kty").value("RSA"))
			.andExpect(jsonPath("$.keys[0].alg").value("RS256"))
			.andExpect(jsonPath("$.keys[0].d").doesNotExist());
	}

	@Test
	void adminListaUsuariosMasClienteNao() throws Exception {
		String admin = login(ADMIN_EMAIL, "admin123");
		mvc.perform(autenticado(get("/api/admin/usuarios"), admin)).andExpect(status().isOk());

		String email = "cliente." + ThreadLocalRandom.current().nextInt(1_000_000) + "@teste.dev";
		mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"nome":"Cliente","cpf":"%s","email":"%s","senha":"senha123"}""".formatted(cpfAleatorio(), email)))
			.andExpect(status().isCreated());
		mvc.perform(autenticado(get("/api/admin/usuarios"), login(email, "senha123"))).andExpect(status().isForbidden());
		mvc.perform(get("/api/admin/usuarios")).andExpect(status().isUnauthorized());
	}

	@Test
	void adminGerenciaUsuariosMasNaoTiraOProprioAcesso() throws Exception {
		String admin = login(ADMIN_EMAIL, "admin123");
		String email = "analista." + ThreadLocalRandom.current().nextInt(1_000_000) + "@teste.dev";
		String criado = mvc.perform(autenticado(post("/api/admin/usuarios"), admin).contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"nome":"Ana Analista","cpf":"%s","email":"%s","senha":"senha123","role":"ANALISTA"}"""
				.formatted(cpfAleatorio(), email)))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.role").value("ANALISTA"))
			.andReturn()
			.getResponse()
			.getContentAsString();
		Number analistaId = JsonPath.read(criado, "$.id");

		// Desativar outro usuário funciona; ele deixa de conseguir entrar
		mvc.perform(autenticado(patch("/api/admin/usuarios/{id}", analistaId), admin).contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"ativo": false}""")).andExpect(status().isOk()).andExpect(jsonPath("$.ativo").value(false));
		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"email":"%s","senha":"senha123"}""".formatted(email))).andExpect(status().isUnauthorized());

		// O admin não pode se desativar nem se rebaixar
		Number adminId = JsonPath.read(mvc.perform(autenticado(get("/api/usuarios/me"), admin))
			.andReturn().getResponse().getContentAsString(), "$.id");
		for (String corpo : new String[] { "{\"ativo\": false}", "{\"role\": \"ANALISTA\"}" }) {
			mvc.perform(autenticado(patch("/api/admin/usuarios/{id}", adminId), admin)
				.contentType(MediaType.APPLICATION_JSON).content(corpo)).andExpect(status().isConflict());
		}
	}

	@Test
	void apiInternaExigeAChaveCompartilhada() throws Exception {
		mvc.perform(get("/internal/usuarios").param("ids", "1")).andExpect(status().isForbidden());
		mvc.perform(get("/internal/usuarios").param("ids", "1").header("X-Internal-Key", "errada"))
			.andExpect(status().isForbidden());
		mvc.perform(get("/internal/usuarios").param("ids", "1").header("X-Internal-Key", "chave-de-teste"))
			.andExpect(status().isOk());
	}

	@Test
	void simuladosSaoCriadosEmLoteRemovidosEPodemLogar() throws Exception {
		String corpo = """
				{"senha":"simulado123","usuarios":[
				  {"nome":"Sim Um","cpf":"91000000001","email":"sim1@orangesentinel.sim","criadoEm":"2026-10-01T10:00:00Z"},
				  {"nome":"Sim Dois","cpf":"91000000002","email":"sim2@orangesentinel.sim","criadoEm":"2026-10-02T10:00:00Z"}]}""";
		String resp = mvc.perform(post("/internal/usuarios/simulados").header("X-Internal-Key", "chave-de-teste")
			.contentType(MediaType.APPLICATION_JSON)
			.content(corpo)).andExpect(status().isCreated()).andExpect(jsonPath("$.ids.length()").value(2)).andReturn()
			.getResponse().getContentAsString();
		Number primeiro = JsonPath.read(resp, "$.ids[0]");
		login("sim1@orangesentinel.sim", "simulado123");

		// Segunda geração sem limpar é recusada
		mvc.perform(post("/internal/usuarios/simulados").header("X-Internal-Key", "chave-de-teste")
			.contentType(MediaType.APPLICATION_JSON)
			.content(corpo)).andExpect(status().isConflict());

		mvc.perform(delete("/internal/usuarios/simulados").header("X-Internal-Key", "chave-de-teste"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.removidos").value(2));
		mvc.perform(get("/internal/usuarios").param("ids", String.valueOf(primeiro.longValue()))
			.header("X-Internal-Key", "chave-de-teste")).andExpect(jsonPath("$.length()").value(0));
	}

	private String login(String email, String senha) throws Exception {
		String resp = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"email":"%s","senha":"%s"}""".formatted(email, senha)))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString();
		return JsonPath.read(resp, "$.token");
	}

	private static MockHttpServletRequestBuilder autenticado(MockHttpServletRequestBuilder req, String token) {
		return req.header("Authorization", "Bearer " + token);
	}

	private static String cpfAleatorio() {
		return "1" + String.format("%010d", ThreadLocalRandom.current().nextLong(10_000_000_000L));
	}

}
