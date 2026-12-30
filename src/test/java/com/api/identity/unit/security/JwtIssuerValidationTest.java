package com.api.identity.unit.security;

import com.api.identity.shared.config.properties.JwtProperties;
import com.api.identity.shared.security.SecurityConfiguration;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidationException;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtIssuerValidationTest {

    private static final String ISSUER = "https://id.example.test/realms/m2";

    @Test
    void rejectsAForeignIssuerOnlyWhenTheExpectedIssuerIsConfigured() throws IOException, JOSEException {
        var key = new RSAKeyGenerator(2048).keyID("k1").generate();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/certs", exchange -> {
            var body = new JWKSet(key.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            var jwks = "http://127.0.0.1:" + server.getAddress().getPort() + "/certs";
            var decoder = decoder(jwks, ISSUER);

            assertThat(decoder.decode(token(key, ISSUER)).getSubject()).isEqualTo("u1");
            var foreign = token(key, "https://other.example.test");
            assertThatThrownBy(() -> decoder.decode(foreign)).isInstanceOf(JwtValidationException.class);
            assertThat(decoder(jwks, "").decode(foreign).getSubject()).isEqualTo("u1");
        } finally {
            server.stop(0);
        }
    }

    private static JwtDecoder decoder(String jwks, String expectedIssuer) {
        var properties = new JwtProperties(ISSUER, jwks, expectedIssuer);
        return new SecurityConfiguration(null, properties, null).jwtDecoder();
    }

    private static String token(RSAKey key, String issuer) throws JOSEException {
        var claims = new JWTClaimsSet.Builder()
                .issuer(issuer)
                .subject("u1")
                .expirationTime(Date.from(Instant.now().plusSeconds(60)))
                .build();
        var jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build(), claims);
        jwt.sign(new RSASSASigner(key));
        return jwt.serialize();
    }
}
