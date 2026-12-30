package com.api.identity.dto.apikeys;

/** The only time the key itself leaves the service. */
public record CreatedApiKey(ApiKeyDTO details, String key) {
}
