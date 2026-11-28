package com.example.demo.auth;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import org.springframework.stereotype.Component;

/** PBKDF2-HMAC-SHA256, salt individual, comparacao de tempo constante. */
@Component
public class PasswordHasher {
    private static final int ITERACOES = 310_000;
    private static final int BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    public String gerarHash(String senha) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        byte[] hash = derivar(senha, salt, ITERACOES);
        return "pbkdf2_sha256$" + ITERACOES + "$" + ENCODER.encodeToString(salt) + "$" + ENCODER.encodeToString(hash);
    }

    public boolean conferir(String senha, String hashArmazenado) {
        if (senha == null || hashArmazenado == null) return false;
        try {
            String[] partes = hashArmazenado.split("\\$", -1);
            if (partes.length != 4 || !"pbkdf2_sha256".equals(partes[0])) return false;
            int iteracoes = Integer.parseInt(partes[1]);
            if (iteracoes < 100_000 || iteracoes > 1_000_000) return false;
            byte[] sal = DECODER.decode(partes[2]);
            byte[] esperado = DECODER.decode(partes[3]);
            if (sal.length != 16 || esperado.length != 32) return false;
            return MessageDigest.isEqual(esperado, derivar(senha, sal, iteracoes));
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private byte[] derivar(String senha, byte[] sal, int iteracoes) {
        PBEKeySpec spec = new PBEKeySpec(senha.toCharArray(), sal, iteracoes, BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (Exception ex) {
            throw new IllegalStateException("Falha no mecanismo de protecao de senhas", ex);
        } finally {
            spec.clearPassword();
        }
    }
}
