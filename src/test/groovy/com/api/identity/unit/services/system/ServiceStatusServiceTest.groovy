package com.api.identity.unit.services.system

import com.api.identity.application.system.ServiceStatusService
import com.api.identity.domain.apikeys.Api
import com.api.identity.domain.apikeys.ApiRepository
import com.api.identity.dto.admin.ServiceHeartbeat
import com.api.identity.dto.admin.ServiceState
import com.api.identity.infrastructure.system.DockerHubReleases
import com.api.identity.infrastructure.system.OwnHealth
import org.springframework.boot.info.BuildProperties
import spock.lang.Specification

import java.time.Instant

class ServiceStatusServiceTest extends Specification {

    def apis = Mock(ApiRepository)
    def releases = Mock(DockerHubReleases)
    def health = Mock(OwnHealth)
    def build = new BuildProperties(new Properties(version: "1.0.0"))
    def service = new ServiceStatusService(apis, releases, health, build)
    def now = Instant.parse("2026-01-01T10:00:00Z")

    def setup() {
        health.isUp() >> true
        apis.findAll() >> ["eva-client", "api-movements", "api-keep"].collect { Api.builder().name(it).build() }
        releases.latestVersion(_) >> Optional.of("1.2.0")
    }

    def "reports each app from its last heartbeat"() {
        given:
        service.record(ServiceHeartbeat.builder().name("api-keep").version("1.2.0").healthy(healthy).build(), now.minusSeconds(age))

        when:
        def keep = service.statuses(now).find { it.name() == "api-keep" }

        then:
        keep.state() == state
        !keep.updateAvailable()

        where:
        healthy | age | state
        true    | 10  | ServiceState.UP
        false   | 10  | ServiceState.DEGRADED
        true    | 600 | ServiceState.OFFLINE
    }

    def "lists identity and every registered api, reported or not"() {
        when:
        def statuses = service.statuses(now)

        then:
        statuses*.name() == ["identity", "api-keep", "api-movements"]
        statuses*.state() == [ServiceState.UP, ServiceState.OFFLINE, ServiceState.OFFLINE]
        statuses.first().updateAvailable()
    }

    def "does not list services missing from the apis table"() {
        when:
        service.record(ServiceHeartbeat.builder().name("other").version("1").healthy(true).build(), now)

        then:
        service.statuses(now)*.name() == ["identity", "api-keep", "api-movements"]
    }
}
