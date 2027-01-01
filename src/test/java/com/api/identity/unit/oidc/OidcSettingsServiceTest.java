package com.api.identity.unit.oidc;

import com.api.identity.application.oidc.OidcSettingsService;
import com.api.identity.domain.oidc.OidcConfig;
import com.api.identity.domain.oidc.OidcConfigRepository;
import com.api.identity.dto.oidc.OidcSettings;
import com.api.identity.shared.exception.BusinessException;
import com.api.identity.shared.exception.PermissionDeniedException;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(OutputCaptureExtension.class)
class OidcSettingsServiceTest {

    private static HttpServer provider;
    private static String base;
    private static OidcSettings entered;

    @BeforeAll
    static void startProvider() throws IOException, JOSEException {
        var keys = new JWKSet(new RSAKeyGenerator(2048).keyID("k1").generate().toPublicJWK()).toString();
        provider = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        serve("/certs", keys);
        serve("/empty", "{\"keys\":[]}");
        serve("/html", "<html></html>");
        provider.start();
        base = "http://127.0.0.1:" + provider.getAddress().getPort();
        entered = new OidcSettings(
                "https://id.example.test", base + "/certs", "groups", "openid email", Map.of("keep", "fe-keep"));
    }

    @AfterAll
    static void stopProvider() {
        provider.stop(0);
    }

    private static void serve(String path, String content) {
        provider.createContext(path, exchange -> {
            var body = content.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
    }

    private static final class InMemory implements OidcConfigRepository {
        private OidcConfig stored;

        @Override
        public Optional<OidcConfig> find() {
            return Optional.ofNullable(stored);
        }

        @Override
        public void save(OidcConfig config) {
            stored = config;
        }
    }

    @Test
    void setupNeedsTheLoggedTokenAndClosesAfterwards(CapturedOutput output) {
        var repository = new InMemory();
        var service = new OidcSettingsService(repository);
        service.openSetup();
        var matcher = Pattern.compile("Setup token: (\\S+)").matcher(output.getAll());
        assertThat(matcher.find()).isTrue();
        var token = matcher.group(1);

        assertThatThrownBy(() -> service.setup("wrong", entered)).isInstanceOf(PermissionDeniedException.class);
        assertThat(repository.stored).isNull();

        service.setup(token, entered);
        assertThat(service.effective()).isEqualTo(entered);
        assertThatThrownBy(() -> service.setup(token, entered)).isInstanceOf(PermissionDeniedException.class);
    }

    @Test
    void refusesUrlsThatWouldBreakEveryResponse() {
        var repository = new InMemory();
        var service = new OidcSettingsService(repository);

        for (var issuer : new String[] {"https://a b", "https:///realm"}) {
            var settings = new OidcSettings(issuer, "http://id.internal/certs", "", "", Map.of());
            assertThatThrownBy(() -> service.save(settings)).isInstanceOf(BusinessException.class);
        }
        assertThat(repository.stored).isNull();
    }

    @Test
    void refusesAJwksThatCannotVerifyTokens() {
        var repository = new InMemory();
        var service = new OidcSettingsService(repository);

        for (var jwks : new String[] {base + "/missing", base + "/empty", base + "/html"}) {
            var settings = new OidcSettings("https://id.example.test", jwks, "", "", Map.of());
            assertThatThrownBy(() -> service.save(settings)).isInstanceOf(BusinessException.class);
        }
        assertThat(repository.stored).isNull();
    }

    @Test
    void aStoredConfigurationKeepsSetupClosed(CapturedOutput output) {
        var repository = new InMemory();
        repository.stored = new OidcConfig(1L, "https://db.example.test", null, null, null, Map.of());
        var service = new OidcSettingsService(repository);
        service.openSetup();

        assertThat(service.effective().jwksUrl()).isEmpty();
        assertThat(service.effective().rolesClaim()).isEqualTo("realm_access.roles");
        assertThat(service.effective().scope()).isEqualTo("openid profile email");
        assertThat(output.getAll()).doesNotContain("Setup token");
    }

    @Test
    void addsAClientWithoutTouchingTheRest() {
        var repository = new InMemory();
        var service = new OidcSettingsService(repository);
        service.save(entered);

        service.putClient("eva", "eva-client");

        assertThat(service.effective()).isEqualTo(new OidcSettings(entered.issuerUrl(), entered.jwksUrl(),
                entered.rolesClaim(), entered.scope(), Map.of("keep", "fe-keep", "eva", "eva-client")));
    }

    @Test
    void replacesTheClientOfAnExistingApp() {
        var service = new OidcSettingsService(new InMemory());
        service.save(entered);

        service.putClient("keep", "other-keep");

        assertThat(service.effective().clients()).isEqualTo(Map.of("keep", "other-keep"));
    }

    @Test
    void refusesToAddAClientBeforeTheFirstSetup() {
        var repository = new InMemory();
        var service = new OidcSettingsService(repository);

        assertThatThrownBy(() -> service.putClient("eva", "eva-client")).isInstanceOf(BusinessException.class);
        assertThat(repository.stored).isNull();
    }

    @Test
    void refusesABlankOrOversizedAppName() {
        var service = new OidcSettingsService(new InMemory());
        service.save(entered);

        assertThatThrownBy(() -> service.putClient(" ", "x")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.putClient("a".repeat(65), "x")).isInstanceOf(BusinessException.class);
    }
}
