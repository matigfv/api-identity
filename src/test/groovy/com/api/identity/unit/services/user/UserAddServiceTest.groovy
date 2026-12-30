package com.api.identity.unit.services.user

import com.api.identity.domain.apikeys.Api
import com.api.identity.domain.onboarding.OnboardingDone
import com.api.identity.domain.users.User
import com.api.identity.domain.users.UserType
import com.api.identity.shared.exception.EntityAlreadyExistsException
import com.api.identity.shared.exception.PermissionDeniedException
import com.api.identity.shared.exception.RateLimitExceededException
import com.api.identity.application.users.UserMapper
import com.api.identity.dto.users.UserMe
import com.api.identity.dto.users.UserToAdd
import com.api.identity.domain.onboarding.OnboardingDoneRepository
import com.api.identity.domain.users.UserRepository
import com.api.identity.application.apikeys.ApiService
import com.api.identity.shared.ratelimit.RateLimiterService
import com.api.identity.application.users.UserAddService
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import spock.lang.Specification

class UserAddServiceTest extends Specification {

    UserRepository userRepository = Mock(UserRepository)
    OnboardingDoneRepository onboardingDoneRepository = Mock(OnboardingDoneRepository)
    UserMapper userMapper = Mock(UserMapper)
    ApiService apiService = Mock(ApiService)
    RateLimiterService rateLimiterService = Mock(RateLimiterService)

    UserAddService service = new UserAddService(userRepository, onboardingDoneRepository, userMapper, apiService, rateLimiterService)

    def request = UserToAdd.builder()
            .email("new@example.com").givenName("Nueva").familyName("Persona")
            .isFirstLogin(true).userType(UserType.PERSONAL).build()

    def setup() {
        authenticateAs("new@example.com", "ROLE_FAMILY")
    }

    def cleanup() {
        SecurityContextHolder.clearContext()
    }

    def "createLogInUser - creates a new user and its onboarding row when neither exists"() {
        given:
        rateLimiterService.tryAcquire(_, _, _) >> true
        userRepository.findByEmail("new@example.com") >> Optional.empty()
        onboardingDoneRepository.findByUserEmailAndApiName("new@example.com", "api-keep") >> Optional.empty()
        apiService.getOrCreate("api-keep") >> Api.builder().id(1L).name("api-keep").build()
        userMapper.toUserMe(_ as User, false, false, ["ROLE_FAMILY"]) >> UserMe.builder().email("new@example.com").build()

        when:
        service.createLogInUser(request, "api-keep")

        then:
        1 * userRepository.save(_ as User) >> { User u -> u }
        1 * onboardingDoneRepository.save(_ as OnboardingDone) >>
                OnboardingDone.builder().id(1L).isFirstLogin(false).hasSeenTour(false).build()
    }

    def "createLogInUser - reuses an existing user and only creates the onboarding row"() {
        given:
        rateLimiterService.tryAcquire(_, _, _) >> true
        def existing = User.builder().id(7L).email("new@example.com").userType(UserType.PERSONAL).build()
        userRepository.findByEmail("new@example.com") >> Optional.of(existing)
        onboardingDoneRepository.findByUserEmailAndApiName("new@example.com", "api-keep") >> Optional.empty()
        apiService.getOrCreate("api-keep") >> Api.builder().id(1L).name("api-keep").build()
        userMapper.toUserMe(existing, false, false, ["ROLE_FAMILY"]) >> UserMe.builder().email("new@example.com").build()

        when:
        service.createLogInUser(request, "api-keep")

        then:
        0 * userRepository.save(_)
        1 * onboardingDoneRepository.save(_ as OnboardingDone) >>
                OnboardingDone.builder().id(1L).isFirstLogin(false).hasSeenTour(false).build()
    }

    def "createLogInUser - throws when the user already completed onboarding for that api"() {
        given:
        rateLimiterService.tryAcquire(_, _, _) >> true
        def existing = User.builder().id(7L).email("new@example.com").build()
        userRepository.findByEmail("new@example.com") >> Optional.of(existing)
        onboardingDoneRepository.findByUserEmailAndApiName("new@example.com", "api-keep") >>
                Optional.of(OnboardingDone.builder().id(3L).build())

        when:
        service.createLogInUser(request, "api-keep")

        then:
        thrown(EntityAlreadyExistsException)
    }

    def "createLogInUser - throws PermissionDeniedException when there is no authenticated user"() {
        given:
        rateLimiterService.tryAcquire(_, _, _) >> true
        SecurityContextHolder.clearContext()

        when:
        service.createLogInUser(request, "api-keep")

        then:
        thrown(PermissionDeniedException)
    }

    def "createLogInUser - throws PermissionDeniedException when the request email doesn't match the authenticated user's"() {
        given:
        authenticateAs("someone-else@example.com", "ROLE_FAMILY")

        when:
        service.createLogInUser(request, "api-keep")

        then:
        thrown(PermissionDeniedException)
        0 * rateLimiterService.tryAcquire(_, _, _)
        0 * userRepository.save(_)
        0 * onboardingDoneRepository.save(_)
    }

    def "createLogInUser - accepts a request email that only differs in case from the authenticated user's"() {
        given:
        authenticateAs("New@Example.com", "ROLE_FAMILY")
        rateLimiterService.tryAcquire(_, _, _) >> true
        userRepository.findByEmail("new@example.com") >> Optional.empty()
        onboardingDoneRepository.findByUserEmailAndApiName("new@example.com", "api-keep") >> Optional.empty()
        apiService.getOrCreate("api-keep") >> Api.builder().id(1L).name("api-keep").build()
        userMapper.toUserMe(_ as User, false, false, ["ROLE_FAMILY"]) >> UserMe.builder().email("new@example.com").build()

        when:
        service.createLogInUser(request, "api-keep")

        then:
        1 * userRepository.save(_ as User) >> { User u -> u }
        1 * onboardingDoneRepository.save(_ as OnboardingDone) >>
                OnboardingDone.builder().id(1L).isFirstLogin(false).hasSeenTour(false).build()
    }

    def "createLogInUser - throws RateLimitExceededException and touches nothing when the limiter rejects"() {
        given:
        // Sin stub para tryAcquire: un Mock sin interacción declarada devuelve `false` para un
        // método que retorna boolean — el escenario "límite excedido" que queremos simular.

        when:
        service.createLogInUser(request, "api-keep")

        then:
        thrown(RateLimitExceededException)
        0 * userRepository.save(_)
        0 * onboardingDoneRepository.save(_)
    }

    private static void authenticateAs(String email, String... roles) {
        def authorities = roles.collect { new SimpleGrantedAuthority(it) }
        def auth = new UsernamePasswordAuthenticationToken(email, null, authorities)
        SecurityContextHolder.getContext().setAuthentication(auth)
    }
}
