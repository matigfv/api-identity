package com.api.identity.unit.mappers

import com.api.identity.domain.users.User
import com.api.identity.domain.workspaces.Workspace
import com.api.identity.domain.workspaces.WorkspaceMember
import com.api.identity.domain.workspaces.WorkspaceRole
import com.api.identity.application.workspaces.WorkspaceMemberMapper
import spock.lang.Specification

import java.time.LocalDateTime

class WorkspaceMemberMapperTest extends Specification {

    WorkspaceMemberMapper mapper = new WorkspaceMemberMapper()

    def "toDTO - includes memberDetails with userId, email and role for every member"() {
        given:
        def workspace = Workspace.builder().id(1L).name("Casa").build()
        def owner = User.builder().id(10L).email("owner@example.com").build()
        def collaborator = User.builder().id(11L).email("collab@example.com").build()
        def ownerMembership = WorkspaceMember.builder()
                .id(100L).workspace(workspace).user(owner).role(WorkspaceRole.OWNER).joinedAt(LocalDateTime.now()).build()
        def collaboratorMembership = WorkspaceMember.builder()
                .id(101L).workspace(workspace).user(collaborator).role(WorkspaceRole.COLLABORATOR).joinedAt(LocalDateTime.now()).build()

        when:
        def result = mapper.toDTO([ownerMembership, collaboratorMembership], 10L, null)

        then:
        result.size() == 1
        def dto = result[0]
        dto.metadata().memberDetails().size() == 2
        dto.metadata().memberDetails()[0] == new com.api.identity.dto.workspaces.WorkspaceMemberDTO.MemberDetail(10L, "owner@example.com", WorkspaceRole.OWNER)
        dto.metadata().memberDetails()[1] == new com.api.identity.dto.workspaces.WorkspaceMemberDTO.MemberDetail(11L, "collab@example.com", WorkspaceRole.COLLABORATOR)
        dto.metadata().role() == WorkspaceRole.OWNER
    }

    def "toDTO - resolves the calling user's own role even when they're not first in the list"() {
        given:
        def workspace = Workspace.builder().id(1L).name("Casa").build()
        def owner = User.builder().id(10L).email("owner@example.com").build()
        def caller = User.builder().id(12L).email("caller@example.com").build()
        def ownerMembership = WorkspaceMember.builder()
                .id(100L).workspace(workspace).user(owner).role(WorkspaceRole.OWNER).build()
        def callerMembership = WorkspaceMember.builder()
                .id(102L).workspace(workspace).user(caller).role(WorkspaceRole.READ_ONLY).build()

        when:
        def result = mapper.toDTO([ownerMembership, callerMembership], 12L, null)

        then:
        result[0].metadata().role() == WorkspaceRole.READ_ONLY
    }

    def "toDTO - flags isDefault only on the workspace matching the default workspace id"() {
        given:
        def casa = Workspace.builder().id(1L).name("Casa").build()
        def trabajo = Workspace.builder().id(2L).name("Trabajo").build()
        def caller = User.builder().id(10L).email("caller@example.com").build()
        def inCasa = WorkspaceMember.builder().id(100L).workspace(casa).user(caller).role(WorkspaceRole.OWNER).build()
        def inTrabajo = WorkspaceMember.builder().id(101L).workspace(trabajo).user(caller).role(WorkspaceRole.COLLABORATOR).build()

        when:
        def result = mapper.toDTO([inCasa, inTrabajo], 10L, 2L)

        then:
        !result[0].metadata().isDefault()
        result[1].metadata().isDefault()
    }

    def "toDTO - no workspace is flagged as default when there is no default workspace id"() {
        given:
        def casa = Workspace.builder().id(1L).name("Casa").build()
        def caller = User.builder().id(10L).email("caller@example.com").build()
        def inCasa = WorkspaceMember.builder().id(100L).workspace(casa).user(caller).role(WorkspaceRole.OWNER).build()

        when:
        def result = mapper.toDTO([inCasa], 10L, null)

        then:
        !result[0].metadata().isDefault()
    }
}
