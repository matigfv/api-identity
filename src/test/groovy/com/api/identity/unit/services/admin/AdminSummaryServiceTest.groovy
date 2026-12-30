package com.api.identity.unit.services.admin

import com.api.identity.domain.workspaces.InvitationStatus
import com.api.identity.domain.users.UserRepository
import com.api.identity.domain.workspaces.WorkspaceInvitationRepository
import com.api.identity.domain.workspaces.WorkspaceRepository
import com.api.identity.application.admin.AdminSummaryService
import spock.lang.Specification

class AdminSummaryServiceTest extends Specification {

    UserRepository userRepository = Mock(UserRepository)
    WorkspaceRepository workspaceRepository = Mock(WorkspaceRepository)
    WorkspaceInvitationRepository workspaceInvitationRepository = Mock(WorkspaceInvitationRepository)

    AdminSummaryService service = new AdminSummaryService(
            userRepository, workspaceRepository, workspaceInvitationRepository)

    def "getSummary - aggregates counts from all three repositories"() {
        given:
        userRepository.count() >> 42L
        workspaceRepository.countByIsActiveTrueAndNameNotIgnoreCase("default") >> 17L
        workspaceRepository.countByIsActiveTrueAndNameNotIgnoreCaseAndCreatedAtGreaterThanEqual("default", _) >> 3L
        workspaceInvitationRepository.countByStatus(InvitationStatus.PENDING) >> 5L

        when:
        def result = service.getSummary()

        then:
        result.totalUsers() == 42L
        result.totalWorkspaces() == 17L
        result.workspacesCreatedThisMonth() == 3L
        result.pendingInvitations() == 5L
    }
}
