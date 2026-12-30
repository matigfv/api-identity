package com.api.identity.api.onboarding;

import com.api.identity.dto.onboarding.OnboardingStartRequest;
import com.api.identity.dto.onboarding.OnboardingStartResponse;
import com.api.identity.application.apikeys.SourceServiceResolver;
import com.api.identity.application.onboarding.OnboardingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/onboarding")
@Tag(name = "Onboarding", description = "API de onboarding")
@RequiredArgsConstructor
public class OnboardingController {
    private final OnboardingService onboardingService;
    private final SourceServiceResolver sourceServiceResolver;

    @Operation(
            summary = "Alta atómica: usuario + workspaces iniciales",
            description = "Crea (o reutiliza) al usuario autenticado y sus workspaces iniciales en una sola "
                    + "transacción. Reemplaza el par POST /v1/users + POST /v1/workspaces que cada app "
                    + "orquestaba por separado — si algo falla, no queda un usuario sin ningún workspace.",
            responses = {
                    @ApiResponse(
                            responseCode = "201",
                            description = "Usuario y workspaces creados",
                            content = @Content(
                                    mediaType = "application/json",
                                    schema = @Schema(implementation = OnboardingStartResponse.class)
                            )
                    ),
                    @ApiResponse(
                            responseCode = "409",
                            description = "Ya existe un onboarding para ese usuario en esta API"
                    )
            }
    )
    @PostMapping("/start")
    @ResponseStatus(HttpStatus.CREATED)
    public OnboardingStartResponse start(@Valid @RequestBody OnboardingStartRequest request,
                                          @AuthenticationPrincipal Jwt jwt) {
        return onboardingService.start(request, sourceServiceResolver.resolve(jwt));
    }

    @Operation(
            summary = "Marcar tour como visto",
            description = "Marca que el usuario autenticado ya vio el tour de la aplicación. "
                    + "Esto evita que se muestre el tour en futuros ingresos.",
            responses = {
                    @ApiResponse(
                            responseCode = "204",
                            description = "Tour marcado como visto"
                    )
            }
    )
    @PutMapping("/tour")
    public ResponseEntity<Void> markTourAsSeen(@AuthenticationPrincipal Jwt jwt) {
        onboardingService.markTourAsSeen(sourceServiceResolver.resolve(jwt));
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Marcar first-login como completado",
            description = "Marca que el usuario indicado ya completó su primer ingreso.",
            responses = {
                    @ApiResponse(
                            responseCode = "204",
                            description = "First-login marcado como completado"
                    ),
                    @ApiResponse(
                            responseCode = "404",
                            description = "Usuario inexistente"
                    )
            }
    )
    @PatchMapping("/{userId}/first-login")
    public ResponseEntity<Void> changeUserFirstLoginStatus(@PathVariable Long userId) {
        onboardingService.changeUserFirstLoginStatus(userId);
        return ResponseEntity.noContent().build();
    }
}
