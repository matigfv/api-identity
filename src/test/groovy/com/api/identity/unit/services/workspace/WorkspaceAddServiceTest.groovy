package com.api.identity.unit.services.workspace

import com.api.identity.domain.users.User
import com.api.identity.domain.workspaces.Workspace
import com.api.identity.domain.workspaces.WorkspaceRole
import com.api.identity.dto.workspaces.WorkspaceAdded
import com.api.identity.shared.exception.BusinessException
import com.api.identity.dto.workspaces.AddWorkspaceRecord
import com.api.identity.domain.workspaces.WorkspaceRepository
import com.api.identity.application.users.UserService
import com.api.identity.application.workspaces.WorkspaceAddService
import spock.lang.Specification

class WorkspaceAddServiceTest extends Specification {

    WorkspaceRepository workspaceRepository = Mock(WorkspaceRepository)
    UserService userService = Mock(UserService)
    WorkspaceAddService service = new WorkspaceAddService(workspaceRepository, userService)

    def setup() {
        userService.getAuthenticatedUser() >> User.builder().id(1L).build()
        workspaceRepository.findByOwnerIdAndNameIn(*_) >> []
    }

    def "createWorkspaces - rejects the reserved name spelled '#name'"() {
        when:
        service.createWorkspaces([new AddWorkspaceRecord(name)])

        then:
        thrown(BusinessException)
        0 * workspaceRepository.saveAll(_)

        where:
        name << ["default", "Default", " dEFAULT "]
    }

    def "createWorkspaces - accepts the exact DEFAULT sent by onboarding, locking the owner first"() {
        when:
        service.createWorkspaces([new AddWorkspaceRecord("DEFAULT")])

        then:
        1 * workspaceRepository.lockOwner(1L)

        then:
        1 * workspaceRepository.saveAll({ it*.name == ["DEFAULT"] }) >> []
    }

    def "createMissingWorkspaces - reuses the owned ones and creates only the rest"() {
        when:
        def result = service.createMissingWorkspaces([new AddWorkspaceRecord("familia"), new AddWorkspaceRecord("Trabajo")])

        then:
        1 * workspaceRepository.findByOwnerIdAndNameIn(1L, ["familia", "Trabajo"], WorkspaceRole.OWNER) >>
                [Workspace.builder().id(5L).name("Familia").build()]
        1 * workspaceRepository.saveAll({ it*.name == ["Trabajo"] }) >>
                [Workspace.builder().id(6L).name("Trabajo").build()]
        result == [new WorkspaceAdded(5L, "familia"), new WorkspaceAdded(6L, "Trabajo")]
    }
}
