package com.api.orangesentinel.auth.security;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.RSAPublicKeySpec;

import org.springframework.security.converter.RsaKeyConverters;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;

/**
 * Criação e leitura do par de chaves RSA que assina os tokens. O {@code kid} é a impressão digital da chave
 * pública, então muda sozinho quando a chave é trocada.
 */
public final class ChavesJwt {

	private ChavesJwt() {
	}

	/** Par efêmero (2048 bits), para desenvolvimento e testes. */
	public static RSAKey gerar() {
		try {
			KeyPairGenerator gerador = KeyPairGenerator.getInstance("RSA");
			gerador.initialize(2048);
			KeyPair par = gerador.generateKeyPair();
			return construir((RSAPublicKey) par.getPublic(), (RSAPrivateKey) par.getPrivate());
		}
		catch (GeneralSecurityException e) {
			throw new IllegalStateException("Não foi possível gerar o par de chaves RSA", e);
		}
	}

	/**
	 * Lê a chave privada em PEM PKCS#8 e deriva a pública. Aceita {@code \n} literal no lugar de quebras de linha,
	 * que é como variáveis de ambiente multilinha costumam chegar.
	 */
	public static RSAKey carregar(String pem) {
		try {
			String normalizado = pem.replace("\\n", "\n").trim();
			RSAPrivateKey privada = RsaKeyConverters.pkcs8()
				.convert(new ByteArrayInputStream(normalizado.getBytes(StandardCharsets.UTF_8)));
			if (!(privada instanceof RSAPrivateCrtKey crt)) {
				throw new IllegalStateException("A chave privada precisa ser RSA (PKCS#8) com parâmetros CRT");
			}
			RSAPublicKey publica = (RSAPublicKey) KeyFactory.getInstance("RSA")
				.generatePublic(new RSAPublicKeySpec(crt.getModulus(), crt.getPublicExponent()));
			return construir(publica, privada);
		}
		catch (GeneralSecurityException | IllegalArgumentException e) {
			throw new IllegalStateException("JWT_PRIVATE_KEY inválida: esperado PEM PKCS#8 de uma chave RSA", e);
		}
	}

	private static RSAKey construir(RSAPublicKey publica, RSAPrivateKey privada) {
		try {
			return new RSAKey.Builder(publica).privateKey(privada)
				.keyUse(KeyUse.SIGNATURE)
				.algorithm(JWSAlgorithm.RS256)
				.keyIDFromThumbprint()
				.build();
		}
		catch (JOSEException e) {
			throw new IllegalStateException("Não foi possível montar a chave JWK", e);
		}
	}

}
