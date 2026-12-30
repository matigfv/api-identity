package com.api.identity.unit.security

import com.api.identity.shared.security.SecurityConfiguration
import spock.lang.Specification

class ContentSecurityPolicyTest extends Specification {

    def "lets the page talk only to itself and the Keycloak origin"() {
        when:
        def policy = SecurityConfiguration.contentSecurityPolicy("https://auth.example.test:8443/realms/m2")

        then:
        policy.contains("connect-src 'self' https://auth.example.test:8443;")
        policy.contains("script-src 'self';")
    }
}
