package com.api.identity.controllers;

import com.api.identity.records.apikey.ApiKeyDTO;
import com.api.identity.records.apikey.ApiKeyIdentity;
import com.api.identity.records.apikey.CreateApiKeyRequest;
import com.api.identity.records.apikey.CreatedApiKey;
import com.api.identity.records.apikey.IntrospectRequest;
import com.api.identity.services.api.ApiKeyService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/v1/api-keys")
@RequiredArgsConstructor
public class ApiKeyController {

    private final ApiKeyService apiKeyService;

    @Operation(summary = "Creates a key; the key is only returned here")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreatedApiKey create(@Valid @RequestBody CreateApiKeyRequest request) {
        return apiKeyService.create(request);
    }

    @Operation(summary = "Lists the active keys of a workspace for an app")
    @GetMapping
    public List<ApiKeyDTO> list(@RequestParam Long workspaceId, @RequestParam String app) {
        return apiKeyService.list(workspaceId, app);
    }

    @Operation(summary = "Revokes a key")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@PathVariable Long id) {
        apiKeyService.revoke(id);
    }

    @Operation(summary = "Tells what a key is; 404 when unknown or revoked")
    @PostMapping("/introspect")
    public ApiKeyIdentity introspect(@Valid @RequestBody IntrospectRequest request) {
        return apiKeyService.introspect(request.key());
    }
}
