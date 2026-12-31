package com.api.identity.unit.oidc;

import com.api.identity.application.oidc.OidcSettingsService;
import com.api.identity.domain.oidc.OidcConfig;
import com.api.identity.domain.oidc.OidcConfigRepository;
import com.api.identity.dto.oidc.OidcSettings;
import com.api.identity.shared.exception.BusinessException;
import com.api.identity.shared.exception.PermissionDeniedException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(OutputCaptureExtension.class)
class OidcSettingsServiceTest {

    private static final OidcSettings ENTERED = new OidcSettings(
            "https://id.example.test", "http://id.internal/certs", "groups", "openid email", Map.of("keep", "fe-keep"));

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

        assertThatThrownBy(() -> service.setup("wrong", ENTERED)).isInstanceOf(PermissionDeniedException.class);
        assertThat(repository.stored).isNull();

        service.setup(token, ENTERED);
        assertThat(service.effective()).isEqualTo(ENTERED);
        assertThatThrownBy(() -> service.setup(token, ENTERED)).isInstanceOf(PermissionDeniedException.class);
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
}
