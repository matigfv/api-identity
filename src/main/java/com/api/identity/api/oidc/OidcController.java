package com.api.identity.api.oidc;

import com.api.identity.application.oidc.OidcSettingsService;
import com.api.identity.dto.oidc.OidcClientRequest;
import com.api.identity.dto.oidc.OidcSettings;
import com.api.identity.dto.oidc.OidcSetupRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/v1")
@Tag(name = "OIDC", description = "Configuración de OIDC compartida por las aplicaciones")
public class OidcController {

    private final OidcSettingsService settingsService;

    @Operation(summary = "Configuración efectiva de OIDC (pública, sin secretos)")
    @GetMapping("/public/oidc")
    public OidcSettings current() {
        return settingsService.effective();
    }

    @Operation(summary = "Primer arranque: requiere el token que identity imprime en el log")
    @PostMapping("/setup")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setup(@Valid @RequestBody OidcSetupRequest request) {
        settingsService.setup(request.token(), request.settings());
    }

    @Operation(summary = "Agregar o actualizar el client de una app sin tocar el resto (ROLE_ADMIN)")
    @PutMapping("/admin/oidc/clients/{app}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void putClient(@PathVariable String app, @Valid @RequestBody OidcClientRequest request) {
        settingsService.putClient(app, request.clientId());
    }

    @Operation(summary = "Cambiar la configuración de OIDC (ROLE_ADMIN)")
    @PutMapping("/admin/oidc")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@Valid @RequestBody OidcSettings settings) {
        settingsService.save(settings);
    }
}
