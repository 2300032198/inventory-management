package com.stockflow.auth.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

/**
 * Exposes the AuthService RSA public key in JWK Set format.
 * Loads a persistent PEM public key from JWT_RSA_PUBLIC_KEY_PATH when configured
 * so restarts preserve the exact key and deterministic kid; falls back to an
 * ephemeral RSA-2048 keypair in isolated unit/integration tests when unset.
 */
@RestController
public class JwksController {

    private final Map<String, Object> jwkSet;

    public JwksController(@Value("${JWT_RSA_PUBLIC_KEY_PATH:}") String publicKeyPath) {
        RSAPublicKey pub = loadOrGeneratePublicKey(publicKeyPath);
        String n = Base64.getUrlEncoder().withoutPadding().encodeToString(pub.getModulus().toByteArray());
        String e = Base64.getUrlEncoder().withoutPadding().encodeToString(pub.getPublicExponent().toByteArray());
        String kid = "sf-rsa-" + computeFingerprint(pub.getEncoded());
        Map<String, Object> jwk = Map.of(
                "kty", "RSA",
                "use", "sig",
                "alg", "RS256",
                "kid", kid,
                "n", n,
                "e", e
        );
        this.jwkSet = Map.of("keys", List.of(jwk));
    }

    @GetMapping("/.well-known/jwks.json")
    public Map<String, Object> jwks() {
        return jwkSet;
    }

    private RSAPublicKey loadOrGeneratePublicKey(String pathStr) {
        if (pathStr != null && !pathStr.isBlank()) {
            try {
                String pem = Files.readString(Path.of(pathStr.trim()));
                String normalized = pem
                        .replace("-----BEGIN PUBLIC KEY-----", "")
                        .replace("-----END PUBLIC KEY-----", "")
                        .replaceAll("\\s+", "");
                byte[] der = Base64.getDecoder().decode(normalized);
                return (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(der));
            } catch (Exception ex) {
                throw new IllegalStateException("Failed to load persistent RSA public key from JWT_RSA_PUBLIC_KEY_PATH", ex);
            }
        }
        try {
            KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
            kpg.initialize(2048);
            KeyPair kp = kpg.generateKeyPair();
            return (RSAPublicKey) kp.getPublic();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("RSA KeyPairGenerator unavailable", ex);
        }
    }

    private String computeFingerprint(byte[] der) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(der);
            return HexFormat.of().formatHex(hash).substring(0, 12);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
