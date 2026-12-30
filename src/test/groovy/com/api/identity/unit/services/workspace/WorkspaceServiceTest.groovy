package com.api.identity.unit.services.workspace

import com.api.identity.domain.users.User
import com.api.identity.domain.workspaces.Workspace
import com.api.identity.domain.workspaces.WorkspaceMember
import com.api.identity.domain.audit.AuditAction
import com.api.identity.domain.users.UserRole
import com.api.identity.domain.workspaces.WorkspaceRole
import com.api.identity.shared.exception.BusinessException
import com.api.identity.shared.exception.EntityNotFoundException
import com.api.identity.shared.exception.PermissionDeniedException
import com.api.identity.application.admin.AdminWorkspaceMapper
import com.api.identity.application.workspaces.WorkspaceMapper
import com.api.identity.application.workspaces.WorkspaceMemberMapper
import com.api.identity.dto.admin.AdminWorkspaceSummaryDTO
import com.api.identity.dto.audit.AuditLogDTO
import com.api.identity.dto.workspaces.WorkspaceDTO
import com.api.identity.domain.workspaces.DefaultWorkspaceRepository
import com.api.identity.domain.workspaces.WorkspaceMemberRepository
import com.api.identity.domain.workspaces.WorkspaceRepository
import com.api.identity.application.audit.AuditLogService
import com.api.identity.application.users.UserService
import com.api.identity.application.workspaces.WorkspaceMembershipService
import com.api.identity.application.workspaces.WorkspaceService
import spock.lang.Specification

class WorkspaceServiceTest extends Specification {

    WorkspaceRepository workspaceRepository = Mock(WorkspaceRepository)
    WorkspaceMapper workspaceMapper = Mock(WorkspaceMapper)
    WorkspaceMemberRepository workspaceMemberRepository = Mock(WorkspaceMemberRepository)
    WorkspaceMemberMapper workspaceMemberMapper = Mock(WorkspaceMemberMapper)
    AdminWorkspaceMapper adminWorkspaceMapper = Mock(AdminWorkspaceMapper)
    UserService userService = Mock(UserService)
    WorkspaceMembershipService workspaceMembershipService = Mock(WorkspaceMembershipService)
    AuditLogService auditLogService = Mock(AuditLogService)
    DefaultWorkspaceRepository defaultWorkspaceRepository = Mock(DefaultWorkspaceRepository)

    WorkspaceService service = new WorkspaceService(
            workspaceRepository,
            workspaceMapper,
            workspaceMemberRepository,
            workspaceMemberMapper,
            adminWorkspaceMapper,
            userService,
            workspaceMembershipService,
            auditLogService,
            defaultWorkspaceRepository)

    def owner = User.builder().id(1L).email("owner@example.com").build()
    def workspace = Workspace.builder().id(10L).name("Casa").build()

    def "getWorkspaceMembers - passes the caller's default workspace id for the calling app to the mapper"() {
        given:
        def membership = WorkspaceMember.builder()
                .id(5L).workspace(workspace).user(owner).role(WorkspaceRole.OWNER).build()
        def expected = []
        userService.getAuthenticatedUser() >> owner
        workspaceMemberRepository.findByWorkspaceOwnerOrMember(1L) >> [membership]
        defaultWorkspaceRepository.findWorkspaceIdByUserIdAndApiName(1L, "api-movements") >> Optional.of(10L)

        when:
        def result = service.getWorkspaceMembers("api-movements")

        then:
        1 * workspaceMemberMapper.toDTO([membership], 1L, 10L) >> expected
        result.is(expected)
    }

    def "getWorkspaceMembers - passes a null default workspace id when the caller has none for the app"() {
        given:
        def membership = WorkspaceMember.builder()
                .id(5L).workspace(workspace).user(owner).role(WorkspaceRole.OWNER).build()
        userService.getAuthenticatedUser() >> owner
        workspaceMemberRepository.findByWorkspaceOwnerOrMember(1L) >> [membership]
        defaultWorkspaceRepository.findWorkspaceIdByUserIdAndApiName(1L, "api-keep") >> Optional.empty()

        when:
        service.getWorkspaceMembers("api-keep")

        then:
        1 * workspaceMemberMapper.toDTO([membership], 1L, null) >> []
    }

    def "leaveWorkspace - removes the membership and records a MEMBER_LEFT audit entry"() {
        given:
        def membership = WorkspaceMember.builder()
                .id(5L).workspace(workspace).user(owner).role(WorkspaceRole.COLLABORATOR).build()
        def other = WorkspaceMember.builder()
                .id(6L).workspace(workspace).user(User.builder().id(2L).build()).role(WorkspaceRole.COLLABORATOR).build()
        userService.getAuthenticatedUser() >> owner
        workspaceMemberRepository.findByWorkspaceIdAndUserId(10L, 1L) >> Optional.of(membership)
        workspaceMemberRepository.findByWorkspaceId(10L) >> [membership, other]

        when:
        service.leaveWorkspace(10L)

        then:
        1 * workspaceMemberRepository.delete(membership)
        1 * auditLogService.record(workspace, AuditAction.MEMBER_LEFT, owner, null)
        0 * workspaceRepository.save(_)
    }

    def "leaveWorkspace - clears the leaving user's default workspace rows for that workspace"() {
        given:
        def membership = WorkspaceMember.builder()
                .id(5L).workspace(workspace).user(owner).role(WorkspaceRole.COLLABORATOR).build()
        userService.getAuthenticatedUser() >> owner
        workspaceMemberRepository.findByWorkspaceIdAndUserId(10L, 1L) >> Optional.of(membership)
        workspaceMemberRepository.findByWorkspaceId(10L) >> [membership]

        when:
        service.leaveWorkspace(10L)

        then:
        1 * workspaceMemberRepository.delete(membership)
        1 * defaultWorkspaceRepository.deleteByUserIdAndWorkspaceId(1L, 10L)
    }

    def "leaveWorkspace - transfers ownership to another member before the owner leaves"() {
        given:
        def membership = WorkspaceMember.builder()
                .id(5L).workspace(workspace).user(owner).role(WorkspaceRole.OWNER).build()
        def other = WorkspaceMember.builder()
                .id(6L).workspace(workspace).user(User.builder().id(2L).build()).role(WorkspaceRole.COLLABORATOR).build()
        userService.getAuthenticatedUser() >> owner
        workspaceMemberRepository.findByWorkspaceIdAndUserId(10L, 1L) >> Optional.of(membership)
        workspaceMemberRepository.findByWorkspaceId(10L) >> [membership, other]

        when:
        service.leaveWorkspace(10L)

        then:
        1 * workspaceMemberRepository.save({ WorkspaceMember m -> m == other && m.role == WorkspaceRole.OWNER })
        1 * workspaceMemberRepository.delete(membership)
        0 * workspaceRepository.save(_)
    }

    def "leaveWorkspace - deactivates the workspace when the last member leaves"() {
        given:
        def membership = WorkspaceMember.builder()
                .id(5L).workspace(workspace).user(owner).role(WorkspaceRole.OWNER).build()
        userService.getAuthenticatedUser() >> owner
        workspaceMemberRepository.findByWorkspaceIdAndUserId(10L, 1L) >> Optional.of(membership)
        workspaceMemberRepository.findByWorkspaceId(10L) >> [membership]

        when:
        service.leaveWorkspace(10L)

        then:
        1 * workspaceMemberRepository.delete(membership)
        0 * workspaceMemberRepository.save(_)
        1 * workspaceRepository.save({ Workspace w -> w == workspace && !w.active })
    }

    def "removeMember - delegates to WorkspaceMembershipService with the authenticated actor"() {
        given:
        userService.getAuthenticatedUser() >> owner

        when:
        service.removeMember(10L, 3L)

        then:
        1 * workspaceMembershipService.removeMembership(10L, owner, 3L)
    }

    def "transferOwnership - delegates to WorkspaceMembershipService with the authenticated actor"() {
        given:
        userService.getAuthenticatedUser() >> owner

        when:
        service.transferOwnership(10L, 3L)

        then:
        1 * workspaceMembershipService.transferOwnership(10L, owner, 3L)
    }

    def "getWorkspaceAuditLog - verifies permission before returning the log"() {
        given:
        userService.getAuthenticatedUser() >> owner
        auditLogService.getByWorkspace(10L) >> [
                new AuditLogDTO(1L, AuditAction.MEMBER_JOINED, "owner@example.com", null, null, null, null, null)
        ]

        when:
        def result = service.getWorkspaceAuditLog(10L)

        then:
        1 * workspaceMembershipService.verifyCanViewAuditLog(10L, owner)
        result.size() == 1
    }

    def "getWorkspaceDTOById - verifies membership before returning the workspace"() {
        given:
        def dto = new WorkspaceDTO(10L, "Casa", "owner@example.com", new WorkspaceDTO.Metadata(["owner@example.com"]))
        userService.getAuthenticatedUser() >> owner
        workspaceRepository.findById(10L) >> Optional.of(workspace)
        workspaceMapper.toDTO(workspace) >> dto

        when:
        def result = service.getWorkspaceDTOById(10L)

        then:
        1 * workspaceMembershipService.verifyMembership(10L, 1L)
        result == dto
    }

    def "getWorkspaceDTOById - throws EntityNotFoundException when the user is not a member (IDOR fix)"() {
        given:
        userService.getAuthenticatedUser() >> owner
        workspaceMembershipService.verifyMembership(10L, 1L) >> {
            throw new EntityNotFoundException("El usuario no pertenece al workspace indicado")
        }

        when:
        service.getWorkspaceDTOById(10L)

        then:
        thrown(EntityNotFoundException)
        0 * workspaceRepository.findById(_)
    }

    def "listAllWorkspacesWithMembers - groups active memberships by workspace id and delegates the mapping to AdminWorkspaceMapper"() {
        given:
        def casa = Workspace.builder().id(10L).name("Casa").build()
        def trabajo = Workspace.builder().id(11L).name("Trabajo").build()
        workspaceRepository.findAllByIsActiveTrue() >> [casa, trabajo]

        def aliceInCasa = WorkspaceMember.builder().id(100L).workspace(casa).user(owner).role(WorkspaceRole.OWNER).build()
        def bobInCasa = WorkspaceMember.builder().id(101L).workspace(casa).user(User.builder().id(2L).build()).role(WorkspaceRole.READ_ONLY).build()
        workspaceMemberRepository.findAllActiveWithWorkspaceAndUser() >> [aliceInCasa, bobInCasa]

        // Contenido arbitrario — records, no mocks, así el == de más abajo compara por valor sin
        // depender de que Spock sepa mockear clases final.
        def casaMembers = [new AdminWorkspaceSummaryDTO.MemberSummary(1L, "owner@example.com", null, null, WorkspaceRole.OWNER, null)]
        def casaDTO = new AdminWorkspaceSummaryDTO(10L, "Casa", null, casaMembers)
        def trabajoDTO = new AdminWorkspaceSummaryDTO(11L, "Trabajo", null, [])

        when:
        def result = service.listAllWorkspacesWithMembers()

        then:
        1 * adminWorkspaceMapper.toMemberSummaries([aliceInCasa, bobInCasa]) >> casaMembers
        1 * adminWorkspaceMapper.toMemberSummaries([]) >> []
        1 * adminWorkspaceMapper.toAdminWorkspaceSummaryDTO(casa, casaMembers) >> casaDTO
        1 * adminWorkspaceMapper.toAdminWorkspaceSummaryDTO(trabajo, []) >> trabajoDTO
        result == [casaDTO, trabajoDTO]
    }

    def "listAllWorkspacesWithMembers - a workspace with no members gets an empty list passed to the mapper"() {
        given:
        def empty = Workspace.builder().id(12L).name("Vacío").build()
        workspaceRepository.findAllByIsActiveTrue() >> [empty]
        workspaceMemberRepository.findAllActiveWithWorkspaceAndUser() >> []
        def emptyDTO = new AdminWorkspaceSummaryDTO(12L, "Vacío", null, [])

        when:
        def result = service.listAllWorkspacesWithMembers()

        then:
        1 * adminWorkspaceMapper.toMemberSummaries([]) >> []
        1 * adminWorkspaceMapper.toAdminWorkspaceSummaryDTO(empty, []) >> emptyDTO
        result == [emptyDTO]
    }

    private WorkspaceMember member(User user, WorkspaceRole role) {
        WorkspaceMember.builder().workspace(workspace).user(user).role(role).build()
    }

    def "renameWorkspace - the owner renames it, trimmed, and it is audited"() {
        given:
        userService.getAuthenticatedUser() >> owner
        workspaceRepository.findById(10L) >> Optional.of(workspace)
        workspaceMemberRepository.findByWorkspaceId(10L) >> [member(owner, WorkspaceRole.OWNER)]
        workspaceRepository.findByOwnerIdAndNameIn(1L, ["Familia"], WorkspaceRole.OWNER) >> []

        when:
        service.renameWorkspace(10L, "  Familia  ")

        then:
        workspace.name == "Familia"
        1 * auditLogService.recordRename(workspace, owner, "Casa", "Familia")
        1 * workspaceRepository.lockOwner(1L)
    }

    def "renameWorkspace - an admin who is not a member can rename it"() {
        given:
        def admin = User.builder().id(9L).userRoles([UserRole.ROLE_ADMIN] as Set).build()
        userService.getAuthenticatedUser() >> admin
        workspaceRepository.findById(10L) >> Optional.of(workspace)
        workspaceMemberRepository.findByWorkspaceId(10L) >> [member(owner, WorkspaceRole.OWNER)]
        workspaceRepository.findByOwnerIdAndNameIn(1L, ["Familia"], WorkspaceRole.OWNER) >> []

        when:
        service.renameWorkspace(10L, "Familia")

        then:
        workspace.name == "Familia"
    }

    def "renameWorkspace - a collaborator cannot rename it"() {
        given:
        def other = User.builder().id(2L).userRoles([] as Set).build()
        userService.getAuthenticatedUser() >> other
        workspaceRepository.findById(10L) >> Optional.of(workspace)
        workspaceMemberRepository.findByWorkspaceId(10L) >> [
                member(owner, WorkspaceRole.OWNER), member(other, WorkspaceRole.COLLABORATOR)]

        when:
        service.renameWorkspace(10L, "Familia")

        then:
        thrown(PermissionDeniedException)
        workspace.name == "Casa"
    }

    def "renameWorkspace - rejects '#name'"() {
        given:
        userService.getAuthenticatedUser() >> owner
        workspaceRepository.findById(10L) >> Optional.of(workspace)
        workspaceMemberRepository.findByWorkspaceId(10L) >> [member(owner, WorkspaceRole.OWNER)]
        workspaceRepository.findByOwnerIdAndNameIn(1L, ["Trabajo"], WorkspaceRole.OWNER) >> [
                Workspace.builder().id(11L).name("Trabajo").build()]

        when:
        service.renameWorkspace(10L, name)

        then:
        thrown(BusinessException)
        workspace.name == "Casa"

        where:
        name << ["   ", "Default", "Trabajo"]
    }

    def "renameWorkspace - the hidden default workspace cannot be renamed"() {
        given:
        def hidden = Workspace.builder().id(10L).name("Default").build()
        userService.getAuthenticatedUser() >> owner
        workspaceRepository.findById(10L) >> Optional.of(hidden)
        workspaceMemberRepository.findByWorkspaceId(10L) >> [member(owner, WorkspaceRole.OWNER)]

        when:
        service.renameWorkspace(10L, "Familia")

        then:
        thrown(BusinessException)
    }

    def "renameWorkspace - keeping the same name records nothing"() {
        given:
        userService.getAuthenticatedUser() >> owner
        workspaceRepository.findById(10L) >> Optional.of(workspace)
        workspaceMemberRepository.findByWorkspaceId(10L) >> [member(owner, WorkspaceRole.OWNER)]

        when:
        service.renameWorkspace(10L, " Casa ")

        then:
        0 * auditLogService._
    }
}
