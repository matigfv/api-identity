package com.api.identity.unit.services.workspace

import com.api.identity.entities.User
import com.api.identity.exceptions.BusinessException
import com.api.identity.records.workspaces.AddWorkspaceRecord
import com.api.identity.repositories.WorkspaceRepository
import com.api.identity.services.user.UserService
import com.api.identity.services.workspace.WorkspaceAddService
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
}
