package com.api.identity.unit.services.invitations

import com.api.identity.domain.users.User
import com.api.identity.domain.workspaces.Workspace
import com.api.identity.domain.workspaces.WorkspaceInvitation
import com.api.identity.domain.audit.AuditAction
import com.api.identity.domain.workspaces.InvitationStatus
import com.api.identity.domain.workspaces.WorkspaceRole
import com.api.identity.shared.exception.BusinessException
import com.api.identity.shared.exception.EntityNotFoundException
import com.api.identity.shared.exception.PermissionDeniedException
import com.api.identity.shared.exception.RateLimitExceededException
import com.api.identity.application.workspaces.WorkspaceInvitationMapper
import com.api.identity.dto.workspaces.AcceptRejectInvitationDTO
import com.api.identity.dto.workspaces.WorkspaceSendInvitationDTO
import com.api.identity.dto.workspaces.WorkspaceSentInvitationDTO
import com.api.identity.domain.workspaces.WorkspaceInvitationRepository
import com.api.identity.application.audit.AuditLogService
import com.api.identity.infrastructure.workspaces.InvitationEventPublisher
import com.api.identity.application.workspaces.WorkspaceInvitationService
import com.api.identity.shared.ratelimit.RateLimiterService
import com.api.identity.application.users.UserService
import com.api.identity.application.workspaces.WorkspaceMembershipService
import com.api.identity.application.workspaces.WorkspaceService
import org.slf4j.MDC
import spock.lang.Specification
import spock.lang.Unroll

import java.time.LocalDateTime

class WorkspaceInvitationServiceTest extends Specification {

    WorkspaceInvitationRepository workspaceInvitationRepository = Mock(WorkspaceInvitationRepository)
    WorkspaceInvitationMapper workspaceInvitationMapper = Mock(WorkspaceInvitationMapper)
    UserService userService = Mock(UserService)
    WorkspaceMembershipService workspaceMembershipService = Mock(WorkspaceMembershipService)
    WorkspaceService workspaceService = Mock(WorkspaceService)
    InvitationEventPublisher invitationEventPublisher = Mock(InvitationEventPublisher)
    RateLimiterService rateLimiterService = Mock(RateLimiterService)
    AuditLogService auditLogService = Mock(AuditLogService)

    WorkspaceInvitationService service = new WorkspaceInvitationService(
            workspaceInvitationRepository,
            workspaceInvitationMapper,
            userService,
            workspaceMembershipService,
            workspaceService,
            invitationEventPublisher,
            rateLimiterService,
            auditLogService)

    // Nada de default global acá a propósito: en Spock, la interacción declarada PRIMERO gana
    // cuando varias matchean (no la última) — un default de setup()/field siempre le gana a un
    // stub más específico puesto después en el given: de un test puntual. Cada test que necesita
    // que el rate limiter deje pasar lo stubea explícitamente; el test que verifica el rechazo
    // no stubea nada y aprovecha que un Mock sin stub devuelve `false` para un boolean.
    def inviter = User.builder().id(1L).email("owner@example.com").build()
    def invited = User.builder().id(2L).email("invited@example.com").build()
    def workspace = Workspace.builder().id(10L).name("Casa").build()
    def futureExpiry = LocalDateTime.now().plusDays(1)
    def pastExpiry = LocalDateTime.now().minusDays(1)

    def cleanup() {
        MDC.clear()
    }

    def "sendInvitation - requires the caller to be allowed to invite before creating anything"() {
        given:
        userService.getAuthenticatedUser() >> inviter
        rateLimiterService.tryAcquire(_, _, _) >> true
        workspaceService.findWorkspaceById(10L) >> workspace
        userService.getUserByEmail(["invited@example.com"]) >> [invited]
        workspaceInvitationRepository.findByWorkspaceIdAndStatusAndInvitedUserId(10L, InvitationStatus.PENDING, 2L) >> Optional.empty()
        workspaceInvitationRepository.save(_ as WorkspaceInvitation) >> { WorkspaceInvitation wi -> wi }

        when:
        service.sendInvitation(10L, new WorkspaceSendInvitationDTO(10L, ["invited@example.com"], WorkspaceRole.COLLABORATOR))

        then:
        1 * workspaceMembershipService.verifyCanInvite(10L, inviter)
        1 * invitationEventPublisher.publishInvitationCreated({ it.invitedUserEmail() == "invited@example.com" })
        1 * auditLogService.record(workspace, AuditAction.INVITATION_SENT, inviter, invited)
    }

    @Unroll
    def "sendInvitation - persists the invitation with the requested role #role"() {
        given:
        userService.getAuthenticatedUser() >> inviter
        rateLimiterService.tryAcquire(_, _, _) >> true
        workspaceService.findWorkspaceById(10L) >> workspace
        userService.getUserByEmail(["invited@example.com"]) >> [invited]
        workspaceInvitationRepository.findByWorkspaceIdAndStatusAndInvitedUserId(10L, InvitationStatus.PENDING, 2L) >> Optional.empty()

        when:
        service.sendInvitation(10L, new WorkspaceSendInvitationDTO(10L, ["invited@example.com"], role))

        then:
        1 * workspaceInvitationRepository.save({ WorkspaceInvitation wi -> wi.role == role }) >> { WorkspaceInvitation wi -> wi }

        where:
        role << [WorkspaceRole.COLLABORATOR, WorkspaceRole.READ_ONLY]
    }

    def "sendInvitation - stamps the published event with the request's correlation id"() {
        given:
        MDC.put("correlationId", "trace-abc")
        userService.getAuthenticatedUser() >> inviter
        rateLimiterService.tryAcquire(_, _, _) >> true
        workspaceService.findWorkspaceById(10L) >> workspace
        userService.getUserByEmail(["invited@example.com"]) >> [invited]
        workspaceInvitationRepository.findByWorkspaceIdAndStatusAndInvitedUserId(10L, InvitationStatus.PENDING, 2L) >> Optional.empty()
        workspaceInvitationRepository.save(_ as WorkspaceInvitation) >> { WorkspaceInvitation wi -> wi }

        when:
        service.sendInvitation(10L, new WorkspaceSendInvitationDTO(10L, ["invited@example.com"], WorkspaceRole.COLLABORATOR))

        then:
        1 * invitationEventPublisher.publishInvitationCreated({ it.correlationId() == "trace-abc" })
    }

    def "sendInvitation - a READ_ONLY member is rejected before any invitation is created"() {
        given:
        userService.getAuthenticatedUser() >> inviter
        rateLimiterService.tryAcquire(_, _, _) >> true
        workspaceMembershipService.verifyCanInvite(10L, inviter) >> { throw new PermissionDeniedException("Los miembros de solo lectura no pueden invitar a otros usuarios") }

        when:
        service.sendInvitation(10L, new WorkspaceSendInvitationDTO(10L, ["invited@example.com"], WorkspaceRole.COLLABORATOR))

        then:
        thrown(PermissionDeniedException)
        0 * workspaceInvitationRepository.save(_)
    }

    def "sendInvitation - throws BusinessException and creates nothing when the role is OWNER"() {
        when:
        service.sendInvitation(10L, new WorkspaceSendInvitationDTO(10L, ["invited@example.com"], WorkspaceRole.OWNER))

        then:
        thrown(BusinessException)
        0 * workspaceMembershipService.verifyCanInvite(_, _)
        0 * workspaceInvitationRepository.save(_)
    }

    def "sendInvitation - throws RateLimitExceededException and creates nothing when the limiter rejects"() {
        given:
        userService.getAuthenticatedUser() >> inviter
        // Sin stub para tryAcquire: un Mock sin interacción declarada devuelve `false` para un
        // método que retorna boolean, que es justo el escenario "límite excedido" que queremos.

        when:
        service.sendInvitation(10L, new WorkspaceSendInvitationDTO(10L, ["invited@example.com"], WorkspaceRole.COLLABORATOR))

        then:
        thrown(RateLimitExceededException)
        0 * workspaceMembershipService.verifyCanInvite(_, _)
        0 * workspaceInvitationRepository.save(_)
    }

    def "sendInvitation - skips creating a duplicate when a pending invitation already exists"() {
        given:
        userService.getAuthenticatedUser() >> inviter
        rateLimiterService.tryAcquire(_, _, _) >> true
        workspaceService.findWorkspaceById(10L) >> workspace
        userService.getUserByEmail(["invited@example.com"]) >> [invited]
        workspaceInvitationRepository.findByWorkspaceIdAndStatusAndInvitedUserId(10L, InvitationStatus.PENDING, 2L) >>
                Optional.of(WorkspaceInvitation.builder().id(99L).build())

        when:
        service.sendInvitation(10L, new WorkspaceSendInvitationDTO(10L, ["invited@example.com"], WorkspaceRole.COLLABORATOR))

        then:
        0 * workspaceInvitationRepository.save(_)
    }

    @Unroll
    def "acceptRejectInvitation - accepting adds membership with the invitation's role #role and marks it ACCEPTED"() {
        given:
        def invitation = WorkspaceInvitation.builder()
                .id(5L).invitedUser(invited).invitedBy(inviter).workspace(workspace)
                .status(InvitationStatus.PENDING).role(role).expiresAt(futureExpiry).build()
        userService.getAuthenticatedUser() >> invited
        workspaceInvitationRepository.findById(5L) >> Optional.of(invitation)

        when:
        service.acceptRejectInvitation(new AcceptRejectInvitationDTO(5L, true))

        then:
        invitation.status == InvitationStatus.ACCEPTED
        1 * workspaceMembershipService.addMembership(10L, invited, role)
        1 * workspaceInvitationRepository.save(invitation)
        1 * auditLogService.record(workspace, AuditAction.INVITATION_ACCEPTED, invited, null)
        1 * invitationEventPublisher.publishInvitationAccepted({ it.invitationId() == 5L && it.acceptedByEmail() == "invited@example.com" })

        where:
        role << [WorkspaceRole.COLLABORATOR, WorkspaceRole.READ_ONLY]
    }

    def "acceptRejectInvitation - stamps the published event with the request's correlation id"() {
        given:
        def invitation = WorkspaceInvitation.builder()
                .id(5L).invitedUser(invited).invitedBy(inviter).workspace(workspace)
                .status(InvitationStatus.PENDING).expiresAt(futureExpiry).build()
        MDC.put("correlationId", "trace-xyz")
        userService.getAuthenticatedUser() >> invited
        workspaceInvitationRepository.findById(5L) >> Optional.of(invitation)

        when:
        service.acceptRejectInvitation(new AcceptRejectInvitationDTO(5L, true))

        then:
        1 * invitationEventPublisher.publishInvitationAccepted({ it.correlationId() == "trace-xyz" })
    }

    def "acceptRejectInvitation - rejecting does not add membership"() {
        given:
        def invitation = WorkspaceInvitation.builder()
                .id(5L).invitedUser(invited).invitedBy(inviter).workspace(workspace)
                .status(InvitationStatus.PENDING).expiresAt(futureExpiry).build()
        userService.getAuthenticatedUser() >> invited
        workspaceInvitationRepository.findById(5L) >> Optional.of(invitation)

        when:
        service.acceptRejectInvitation(new AcceptRejectInvitationDTO(5L, false))

        then:
        invitation.status == InvitationStatus.REJECTED
        0 * workspaceMembershipService.addMembership(_, _)
        1 * auditLogService.record(workspace, AuditAction.INVITATION_REJECTED, invited, null)
        0 * invitationEventPublisher.publishInvitationAccepted(_)
    }

    def "acceptRejectInvitation - throws when responding to someone else's invitation"() {
        given:
        def stranger = User.builder().id(99L).email("stranger@example.com").build()
        def invitation = WorkspaceInvitation.builder()
                .id(5L).invitedUser(invited).invitedBy(inviter).workspace(workspace)
                .status(InvitationStatus.PENDING).expiresAt(futureExpiry).build()
        userService.getAuthenticatedUser() >> stranger
        workspaceInvitationRepository.findById(5L) >> Optional.of(invitation)

        when:
        service.acceptRejectInvitation(new AcceptRejectInvitationDTO(5L, true))

        then:
        thrown(EntityNotFoundException)
    }

    def "acceptRejectInvitation - throws BusinessException when already answered"() {
        given:
        def invitation = WorkspaceInvitation.builder()
                .id(5L).invitedUser(invited).invitedBy(inviter).workspace(workspace)
                .status(InvitationStatus.ACCEPTED).expiresAt(futureExpiry).build()
        userService.getAuthenticatedUser() >> invited
        workspaceInvitationRepository.findById(5L) >> Optional.of(invitation)

        when:
        service.acceptRejectInvitation(new AcceptRejectInvitationDTO(5L, true))

        then:
        thrown(BusinessException)
    }

    def "acceptRejectInvitation - throws BusinessException when the invitation expired"() {
        given:
        def invitation = WorkspaceInvitation.builder()
                .id(5L).invitedUser(invited).invitedBy(inviter).workspace(workspace)
                .status(InvitationStatus.PENDING).expiresAt(pastExpiry).build()
        userService.getAuthenticatedUser() >> invited
        workspaceInvitationRepository.findById(5L) >> Optional.of(invitation)

        when:
        service.acceptRejectInvitation(new AcceptRejectInvitationDTO(5L, true))

        then:
        thrown(BusinessException)
        0 * workspaceMembershipService.addMembership(_, _, _)
        0 * workspaceInvitationRepository.save(_)
    }

    def "getSentInvitations - returns the authenticated user's sent invitations, most recent first"() {
        given:
        def sent = [WorkspaceInvitation.builder().id(7L).invitedUser(invited).invitedBy(inviter).workspace(workspace)
                .status(InvitationStatus.PENDING).expiresAt(futureExpiry).build()]
        def dto = new WorkspaceSentInvitationDTO(7L, 10L, "Casa", "invited@example.com", InvitationStatus.PENDING, WorkspaceRole.COLLABORATOR, null, futureExpiry, false)
        userService.getAuthenticatedUser() >> inviter
        workspaceInvitationRepository.findByInvitedByIdOrderByCreatedAtDesc(1L) >> sent
        workspaceInvitationMapper.toSentDTO(sent) >> [dto]

        when:
        def result = service.getSentInvitations()

        then:
        result == [dto]
    }

    def "cancelInvitation - marks a pending invitation sent by the caller as CANCELLED"() {
        given:
        def invitation = WorkspaceInvitation.builder()
                .id(5L).invitedUser(invited).invitedBy(inviter).workspace(workspace)
                .status(InvitationStatus.PENDING).build()
        userService.getAuthenticatedUser() >> inviter
        workspaceInvitationRepository.findById(5L) >> Optional.of(invitation)

        when:
        service.cancelInvitation(5L)

        then:
        invitation.status == InvitationStatus.CANCELLED
        1 * workspaceInvitationRepository.save(invitation)
        1 * auditLogService.record(workspace, AuditAction.INVITATION_CANCELLED, inviter, invited)
    }

    def "cancelInvitation - throws EntityNotFoundException when the caller did not send the invitation"() {
        given:
        def stranger = User.builder().id(99L).email("stranger@example.com").build()
        def invitation = WorkspaceInvitation.builder()
                .id(5L).invitedUser(invited).invitedBy(inviter).workspace(workspace)
                .status(InvitationStatus.PENDING).build()
        userService.getAuthenticatedUser() >> stranger
        workspaceInvitationRepository.findById(5L) >> Optional.of(invitation)

        when:
        service.cancelInvitation(5L)

        then:
        thrown(EntityNotFoundException)
        0 * workspaceInvitationRepository.save(_)
    }

    def "cancelInvitation - throws BusinessException when the invitation was already answered"() {
        given:
        def invitation = WorkspaceInvitation.builder()
                .id(5L).invitedUser(invited).invitedBy(inviter).workspace(workspace)
                .status(InvitationStatus.ACCEPTED).build()
        userService.getAuthenticatedUser() >> inviter
        workspaceInvitationRepository.findById(5L) >> Optional.of(invitation)

        when:
        service.cancelInvitation(5L)

        then:
        thrown(BusinessException)
        0 * workspaceInvitationRepository.save(_)
    }

    def "resendInvitation - extends expiresAt and republishes the invitation-created event"() {
        given:
        def invitation = WorkspaceInvitation.builder()
                .id(5L).invitedUser(invited).invitedBy(inviter).workspace(workspace)
                .status(InvitationStatus.PENDING).role(WorkspaceRole.COLLABORATOR).expiresAt(pastExpiry).build()
        userService.getAuthenticatedUser() >> inviter
        workspaceInvitationRepository.findById(5L) >> Optional.of(invitation)
        rateLimiterService.tryAcquire(_, _, _) >> true

        when:
        service.resendInvitation(5L)

        then:
        invitation.expiresAt.isAfter(LocalDateTime.now())
        1 * workspaceInvitationRepository.save(invitation)
        1 * auditLogService.record(workspace, AuditAction.INVITATION_SENT, inviter, invited)
        1 * invitationEventPublisher.publishInvitationCreated({ it.invitationId() == 5L && it.invitedUserEmail() == "invited@example.com" })
    }

    def "resendInvitation - throws EntityNotFoundException when the caller did not send the invitation"() {
        given:
        def stranger = User.builder().id(99L).email("stranger@example.com").build()
        def invitation = WorkspaceInvitation.builder()
                .id(5L).invitedUser(invited).invitedBy(inviter).workspace(workspace)
                .status(InvitationStatus.PENDING).expiresAt(futureExpiry).build()
        userService.getAuthenticatedUser() >> stranger
        workspaceInvitationRepository.findById(5L) >> Optional.of(invitation)

        when:
        service.resendInvitation(5L)

        then:
        thrown(EntityNotFoundException)
        0 * workspaceInvitationRepository.save(_)
    }

    def "resendInvitation - throws BusinessException when the invitation was already answered"() {
        given:
        def invitation = WorkspaceInvitation.builder()
                .id(5L).invitedUser(invited).invitedBy(inviter).workspace(workspace)
                .status(InvitationStatus.ACCEPTED).expiresAt(futureExpiry).build()
        userService.getAuthenticatedUser() >> inviter
        workspaceInvitationRepository.findById(5L) >> Optional.of(invitation)

        when:
        service.resendInvitation(5L)

        then:
        thrown(BusinessException)
        0 * workspaceInvitationRepository.save(_)
    }

    def "resendInvitation - throws RateLimitExceededException and saves nothing when the limiter rejects"() {
        given:
        def invitation = WorkspaceInvitation.builder()
                .id(5L).invitedUser(invited).invitedBy(inviter).workspace(workspace)
                .status(InvitationStatus.PENDING).expiresAt(pastExpiry).build()
        userService.getAuthenticatedUser() >> inviter
        workspaceInvitationRepository.findById(5L) >> Optional.of(invitation)
        // Sin stub para tryAcquire: un Mock sin interacción declarada devuelve `false`.

        when:
        service.resendInvitation(5L)

        then:
        thrown(RateLimitExceededException)
        0 * workspaceInvitationRepository.save(_)
        0 * invitationEventPublisher.publishInvitationCreated(_)
    }
}
