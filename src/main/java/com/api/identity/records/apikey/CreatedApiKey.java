package com.api.identity.records.apikey;

/** The only time the key itself leaves the service. */
public record CreatedApiKey(ApiKeyDTO details, String key) {
}
