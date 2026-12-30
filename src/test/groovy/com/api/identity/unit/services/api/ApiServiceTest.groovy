package com.api.identity.unit.services.api

import com.api.identity.domain.apikeys.Api
import com.api.identity.application.apikeys.ApiMapper
import org.mapstruct.factory.Mappers
import com.api.identity.dto.apikeys.ApiDTO
import com.api.identity.domain.apikeys.ApiRepository
import com.api.identity.application.apikeys.ApiService
import spock.lang.Specification

class ApiServiceTest extends Specification {

    ApiRepository repository = Mock()
    ApiService service = new ApiService(repository, Mappers.getMapper(ApiMapper))

    def "lists the registered apis"() {
        given:
        repository.findAll() >> [Api.builder().id(3L).name("eva-client").build()]

        expect:
        service.findAll() == [new ApiDTO(3L, "eva-client")]
    }
}
