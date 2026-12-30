package com.api.identity.unit.services.household

import com.api.identity.domain.households.Household
import com.api.identity.domain.households.HouseholdInvitation
import com.api.identity.domain.households.HouseholdMember
import com.api.identity.domain.users.User
import com.api.identity.shared.exception.BusinessException
import com.api.identity.shared.exception.EntityAlreadyExistsException
import com.api.identity.shared.exception.EntityNotFoundException
import com.api.identity.shared.exception.PermissionDeniedException
import com.api.identity.shared.exception.RateLimitExceededException
import com.api.identity.domain.households.HouseholdInvitationRepository
import com.api.identity.shared.ratelimit.RateLimiterService
import java.time.LocalDateTime
import com.api.identity.domain.households.HouseholdMemberRepository
import com.api.identity.domain.households.HouseholdRepository
import com.api.identity.domain.users.UserRepository
import com.api.identity.application.households.HouseholdService
import spock.lang.Specification

class HouseholdServiceTest extends Specification {

    HouseholdRepository householdRepository = Mock(HouseholdRepository)
    HouseholdMemberRepository memberRepository = Mock(HouseholdMemberRepository)
    UserRepository userRepository = Mock(UserRepository)
    HouseholdInvitationRepository invitationRepository = Mock(HouseholdInvitationRepository)
    RateLimiterService rateLimiter = Mock(RateLimiterService)

    HouseholdService service = new HouseholdService(householdRepository, memberRepository, userRepository,
            invitationRepository, rateLimiter)

    Household household = Household.builder().id(1L).name("Casa").build()
    List<HouseholdMember> members = []

    def setup() {
        memberRepository.findByHouseholdIdOrderByLevelAscIdAsc(1L) >> { members }
        invitationRepository.findByHouseholdIdAndExpiresAtAfter(*_) >> []
    }

    private HouseholdMember member(long userId, String email, int level) {
        def user = User.builder().id(userId).email(email).givenName("G$userId").familyName("F$userId").build()
        def m = HouseholdMember.builder().id(userId).household(household).user(user).level(level).build()
        members << m
        memberRepository.findByUserEmail(email) >> Optional.of(m)
        memberRepository.findByUserId(userId) >> Optional.of(m)
        m
    }

    def "get - throws EntityNotFoundException when the caller has no household"() {
        given:
        memberRepository.findByUserEmail("a@x.com") >> Optional.empty()

        when:
        service.get("a@x.com")

        then:
        thrown(EntityNotFoundException)
    }

    def "get - flags supervised only for members with a higher level number"() {
        given:
        member(1, "mom@x.com", 1)
        member(2, "dad@x.com", 0)
        member(3, "kid@x.com", 2)
        member(4, "kid2@x.com", 1)

        when:
        def dto = service.get("mom@x.com")
        def byId = dto.members().collectEntries { [(it.userId()): it] }

        then:
        dto.canManage()
        byId[1L].self() && !byId[1L].supervised()
        !byId[2L].supervised()
        byId[3L].supervised()
        !byId[4L].supervised()
    }

    def "get - canManage flags for level 1 caller: only members with level >= 2"() {
        given:
        member(1, "mom@x.com", 1)
        member(2, "dad@x.com", 0)
        member(3, "kid@x.com", 2)
        member(4, "teen@x.com", 3)
        member(5, "sib@x.com", 1)

        when:
        def byId = service.get("mom@x.com").members().collectEntries { [(it.userId()): it] }

        then:
        !byId[1L].canManage()
        !byId[2L].canManage()
        byId[3L].canManage()
        byId[4L].canManage()
        !byId[5L].canManage()
    }

    def "get - level 0 caller manages everyone except level 0 members"() {
        given:
        member(1, "dad@x.com", 0)
        member(2, "mom@x.com", 1)
        member(3, "kid@x.com", 2)

        when:
        def dto = service.get("dad@x.com")
        def byId = dto.members().collectEntries { [(it.userId()): it] }

        then:
        dto.canManage()
        !byId[1L].canManage()
        byId[2L].canManage()
        byId[3L].canManage()
    }

    def "get - level 2 caller manages nobody, not even level 3"() {
        given:
        member(1, "dad@x.com", 0)
        member(2, "kid@x.com", 2)
        member(3, "teen@x.com", 3)

        when:
        def dto = service.get("kid@x.com")

        then:
        !dto.canManage()
        dto.members().every { !it.canManage() }
    }

    def "create - caller becomes level 0"() {
        given:
        def user = User.builder().id(1L).email("dad@x.com").build()
        userRepository.findByEmail("dad@x.com") >> Optional.of(user)
        memberRepository.existsByUserId(1L) >> false
        householdRepository.save(_) >> { Household h -> h.id = 1L; h }
        memberRepository.save(_) >> { HouseholdMember m -> members << m; m }

        when:
        def dto = service.create("dad@x.com", "Casa")

        then:
        dto.canManage()
        dto.members()*.level() == [0]
    }

    def "create - one household per user (conflict)"() {
        given:
        userRepository.findByEmail("dad@x.com") >> Optional.of(User.builder().id(1L).build())
        memberRepository.existsByUserId(1L) >> true

        when:
        service.create("dad@x.com", "Casa")

        then:
        thrown(EntityAlreadyExistsException)
    }

    def "addMember - level #caller caller invites at level #level without adding anyone or looking up the account"() {
        given:
        member(1, "mom@x.com", caller)
        rateLimiter.tryAcquire(*_) >> true
        memberRepository.findByUserEmail("kid@x.com") >> Optional.empty()
        invitationRepository.findByHouseholdIdAndEmail(1L, "kid@x.com") >> Optional.empty()

        when:
        def dto = service.addMember("mom@x.com", " Kid@X.com ", level)

        then:
        1 * invitationRepository.save({ it.email == "kid@x.com" && it.level == level && it.household == household })
        0 * memberRepository.save(_)
        0 * userRepository._
        dto.members().size() == 1

        where:
        caller | level
        0      | 1
        1      | 2
        1      | 3
    }

    def "addMember - level 1 caller cannot assign level #level"() {
        given:
        member(1, "mom@x.com", 1)

        when:
        service.addMember("mom@x.com", "other@x.com", level)

        then:
        thrown(BusinessException)

        where:
        level << [1, 0]
    }

    def "addMember - rejects a second level 0 from a level 0 caller"() {
        given:
        member(1, "dad@x.com", 0)

        when:
        service.addMember("dad@x.com", "other@x.com", 0)

        then:
        thrown(BusinessException)
    }

    def "addMember - rejects negative level"() {
        given:
        member(1, "dad@x.com", 0)

        when:
        service.addMember("dad@x.com", "other@x.com", -1)

        then:
        thrown(BusinessException)
    }

    def "addMember - denied when caller level is above MANAGE_MAX_LEVEL"() {
        given:
        member(1, "kid@x.com", 2)

        when:
        service.addMember("kid@x.com", "other@x.com", 3)

        then:
        thrown(PermissionDeniedException)
    }

    def "addMember - inviting again updates the same invitation"() {
        given:
        member(1, "dad@x.com", 0)
        rateLimiter.tryAcquire(*_) >> true
        memberRepository.findByUserEmail("kid@x.com") >> Optional.empty()
        def existing = invitation("kid@x.com", 3, members[0].user)
        invitationRepository.findByHouseholdIdAndEmail(1L, "kid@x.com") >> Optional.of(existing)

        when:
        service.addMember("dad@x.com", "kid@x.com", 2)

        then:
        1 * invitationRepository.save(existing)
        existing.level == 2
    }

    def "addMember - rejects someone already in the caller's own household"() {
        given:
        member(1, "dad@x.com", 0)
        member(2, "kid@x.com", 2)
        rateLimiter.tryAcquire(*_) >> true

        when:
        service.addMember("dad@x.com", "kid@x.com", 2)

        then:
        thrown(EntityAlreadyExistsException)
        0 * invitationRepository.save(_)
    }

    def "addMember - is rate limited"() {
        given:
        member(1, "dad@x.com", 0)
        rateLimiter.tryAcquire(*_) >> false

        when:
        service.addMember("dad@x.com", "kid@x.com", 2)

        then:
        thrown(RateLimitExceededException)
        0 * invitationRepository.save(_)
    }

    private HouseholdInvitation invitation(String email, int level, User by, LocalDateTime expires = LocalDateTime.now().plusDays(1)) {
        HouseholdInvitation.builder().id(50L).household(household).email(email).level(level)
                .invitedBy(by).expiresAt(expires).build()
    }

    private User invitee() {
        def user = User.builder().id(9L).email("new@x.com").build()
        userRepository.findByEmail("new@x.com") >> Optional.of(user)
        user
    }

    def "accept - the invitee joins at the invited level and the invitation is consumed"() {
        given:
        def dad = member(1, "dad@x.com", 0)
        invitee()
        def pending = invitation("new@x.com", 2, dad.user)
        invitationRepository.findById(50L) >> Optional.of(pending)
        invitationRepository.existsById(50L) >> true
        memberRepository.existsByUserId(9L) >> false

        when:
        service.accept("new@x.com", 50L)

        then:
        1 * householdRepository.lockById(1L)
        1 * memberRepository.save({ it.user.id == 9L && it.level == 2 }) >> { HouseholdMember m -> m }
        1 * invitationRepository.delete(pending)
    }

    def "accept - refused when #why"() {
        given:
        def dad = member(1, "dad@x.com", inviterLevel)
        invitee()
        invitationRepository.findById(50L) >> Optional.of(
                invitation(email, 2, dad.user, LocalDateTime.now().plusDays(days)))
        memberRepository.existsByUserId(9L) >> alreadyInOne
        invitationRepository.existsById(50L) >> true

        when:
        service.accept("new@x.com", 50L)

        then:
        thrown(error)
        0 * memberRepository.save(_)

        where:
        why                          | email       | days | inviterLevel | alreadyInOne | error
        "it is for someone else"     | "x@x.com"   | 1    | 0            | false        | EntityNotFoundException
        "it expired"                 | "new@x.com" | -1   | 0            | false        | EntityNotFoundException
        "they already have one"      | "new@x.com" | 1    | 0            | true         | EntityAlreadyExistsException
        "the inviter lost the right" | "new@x.com" | 1    | 2            | false        | BusinessException
    }

    def "removeInvitation - the invitee rejects and a manager cancels"() {
        given:
        def dad = member(1, "dad@x.com", 0)
        def pending = invitation("new@x.com", 2, dad.user)
        invitationRepository.existsById(50L) >> true
        invitationRepository.findById(50L) >> Optional.of(pending)

        when:
        service.removeInvitation(caller, 50L)

        then:
        1 * invitationRepository.delete(pending)

        where:
        caller << ["new@x.com", "dad@x.com"]
    }

    def "removeInvitation - someone who cannot manage the invitation gets a 404"() {
        given:
        def dad = member(1, "dad@x.com", 0)
        member(2, "kid@x.com", 2)
        invitationRepository.findById(50L) >> Optional.of(invitation("new@x.com", 3, dad.user))

        when:
        service.removeInvitation("kid@x.com", 50L)

        then:
        thrown(EntityNotFoundException)
        0 * invitationRepository.delete(_)
    }

    def "changeLevel - level 0 caller promotes a child to level 1"() {
        given:
        member(1, "dad@x.com", 0)
        def kid = member(2, "kid@x.com", 2)

        when:
        def dto = service.changeLevel("dad@x.com", 2L, 1)

        then:
        kid.level == 1
        dto.members()*.level() == [0, 1]
    }

    def "changeLevel - level 1 caller re-levels level #from to 3"() {
        given:
        member(1, "mom@x.com", 1)
        def kid = member(2, "kid@x.com", from)

        when:
        service.changeLevel("mom@x.com", 2L, 3)

        then:
        kid.level == 3

        where:
        from << [2, 3]
    }

    def "changeLevel - level 1 caller cannot assign level #level"() {
        given:
        member(1, "mom@x.com", 1)
        member(2, "kid@x.com", 2)

        when:
        service.changeLevel("mom@x.com", 2L, level)

        then:
        thrown(BusinessException)

        where:
        level << [1, 0]
    }

    def "changeLevel - level 1 caller cannot manage level #targetLevel"() {
        given:
        member(1, "mom@x.com", 1)
        member(2, "other@x.com", targetLevel)

        when:
        service.changeLevel("mom@x.com", 2L, 3)

        then:
        thrown(PermissionDeniedException)

        where:
        targetLevel << [0, 1]
    }

    def "changeLevel - level 0 members are untouchable, even by another level 0"() {
        given:
        member(1, "dad@x.com", 0)
        member(2, "mom@x.com", 0)

        when:
        service.changeLevel("dad@x.com", 2L, 1)

        then:
        thrown(PermissionDeniedException)
    }

    def "changeLevel - level 2 cannot manage level 3"() {
        given:
        member(1, "kid@x.com", 2)
        member(2, "teen@x.com", 3)

        when:
        service.changeLevel("kid@x.com", 2L, 4)

        then:
        thrown(PermissionDeniedException)
    }

    def "changeLevel - 404 when the target is not in the caller's household"() {
        given:
        member(1, "dad@x.com", 0)
        def other = HouseholdMember.builder().id(9L).household(Household.builder().id(2L).build())
                .user(User.builder().id(9L).build()).level(1).build()
        memberRepository.findByUserId(9L) >> Optional.of(other)

        when:
        service.changeLevel("dad@x.com", 9L, 2)

        then:
        thrown(EntityNotFoundException)
    }

    def "removeMember - level 1 caller removes a child"() {
        given:
        member(1, "mom@x.com", 1)
        def kid = member(2, "kid@x.com", 2)

        when:
        def dto = service.removeMember("mom@x.com", 2L)

        then:
        1 * memberRepository.delete(kid) >> { members.remove(kid) }
        dto.members()*.level() == [1]
    }

    def "removeMember - level 0 member cannot be removed"() {
        given:
        member(1, "dad@x.com", 0)
        member(2, "mom@x.com", 0)

        when:
        service.removeMember("dad@x.com", 2L)

        then:
        thrown(PermissionDeniedException)
        0 * memberRepository.delete(_)
    }

    def "removeMember - level 1 caller cannot remove level 0 or another level 1"() {
        given:
        member(1, "mom@x.com", 1)
        member(2, "other@x.com", targetLevel)

        when:
        service.removeMember("mom@x.com", 2L)

        then:
        thrown(PermissionDeniedException)

        where:
        targetLevel << [0, 1]
    }

    def "#write locks the household before reading the caller"() {
        given:
        def dad = member(1, "dad@x.com", 0)
        member(2, "kid@x.com", 2)
        rateLimiter.tryAcquire(*_) >> true
        invitationRepository.findByHouseholdIdAndEmail(*_) >> Optional.empty()

        when:
        action(service)

        then:
        1 * householdRepository.lockByMemberEmail(who)

        then:
        (1.._) * memberRepository.findByUserEmail(who) >> Optional.of(who == "dad@x.com" ? dad : members[1])

        where:
        write          | who         | action
        "leave"        | "kid@x.com" | { it.leave("kid@x.com") }
        "changeLevel"  | "dad@x.com" | { it.changeLevel("dad@x.com", 2L, 1) }
        "removeMember" | "dad@x.com" | { it.removeMember("dad@x.com", 2L) }
    }

    def "accept - a cancelled invitation that was already read cannot be accepted"() {
        given:
        def dad = member(1, "dad@x.com", 0)
        invitee()
        invitationRepository.findById(50L) >> Optional.of(invitation("new@x.com", 2, dad.user))
        invitationRepository.existsById(50L) >> false

        when:
        service.accept("new@x.com", 50L)

        then:
        thrown(EntityNotFoundException)
        0 * memberRepository.save(_)
    }

    def "leave - a member without management rights leaves"() {
        given:
        member(1, "dad@x.com", 0)
        def kid = member(2, "kid@x.com", 2)

        when:
        service.leave("kid@x.com")

        then:
        1 * memberRepository.delete(kid)
        0 * householdRepository.delete(_)
    }

    def "leave - the last member also deletes the household"() {
        given:
        def dad = member(1, "dad@x.com", 0)

        when:
        service.leave("dad@x.com")

        then:
        1 * memberRepository.delete(dad)
        1 * householdRepository.delete(household)
    }

    def "leave - a manager leaves when another manager remains"() {
        given:
        def dad = member(1, "dad@x.com", 0)
        member(2, "mom@x.com", 1)

        when:
        service.leave("dad@x.com")

        then:
        1 * memberRepository.delete(dad)
    }

    def "leave - the only manager cannot leave members behind"() {
        given:
        member(1, "dad@x.com", 0)
        member(2, "kid@x.com", 2)

        when:
        service.leave("dad@x.com")

        then:
        thrown(BusinessException)
        0 * memberRepository.delete(_)
    }
}
