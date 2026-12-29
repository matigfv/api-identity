package com.api.identity.unit.services.api

import com.api.identity.entities.Api
import com.api.identity.entities.ApiKey
import com.api.identity.entities.User
import com.api.identity.exceptions.EntityNotFoundException
import com.api.identity.records.apikey.CreateApiKeyRequest
import com.api.identity.repositories.ApiKeyRepository
import com.api.identity.services.api.ApiKeyService
import com.api.identity.services.api.ApiService
import com.api.identity.services.user.UserService
import spock.lang.Specification

class ApiKeyServiceTest extends Specification {

    ApiKeyRepository repository = Mock()
    ApiService apiService = Mock()
    UserService userService = Mock()
    ApiKeyService service = new ApiKeyService(repository, apiService, userService)

    def "stores only the hash and finds the key again by it"() {
        given:
        ApiKey stored = null
        apiService.getOrCreate("api-keep") >> Api.builder().id(1L).name("api-keep").build()
        userService.getAuthenticatedUser() >> Stub(User) { getId() >> 7L }
        repository.save(_) >> { ApiKey key -> stored = key; key.id = 5L; key }

        when:
        def created = service.create(new CreateApiKeyRequest(3L, "api-keep", " Movements "))

        then:
        created.key().startsWith("key_")
        stored.keyHash.length() == 64
        !stored.keyHash.contains(created.key())
        stored.keyPrefix == created.key().take(12)
        stored.name == "Movements"

        when:
        def identity = service.introspect(created.key())

        then:
        1 * repository.findByKeyHashAndRevokedAtIsNull({ it == stored.keyHash }) >> Optional.of(stored)
        identity.workspaceId() == 3L
        identity.app() == "api-keep"
        identity.createdBy() == 7L
    }

    def "revoking marks the key, so the lookup of active ones skips it"() {
        given:
        ApiKey key = ApiKey.builder().id(5L).build()
        repository.findById(5L) >> Optional.of(key)

        when:
        service.revoke(5L)

        then:
        key.revokedAt != null
    }

    def "a key with no active match is not found"() {
        given:
        repository.findByKeyHashAndRevokedAtIsNull(_) >> Optional.empty()

        when:
        service.introspect("key_nope")

        then:
        thrown(EntityNotFoundException)
    }
}
