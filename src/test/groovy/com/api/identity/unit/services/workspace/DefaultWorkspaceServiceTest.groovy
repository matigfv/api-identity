package com.api.identity.unit.services.workspace

import com.api.identity.domain.apikeys.Api
import com.api.identity.domain.workspaces.DefaultWorkspace
import com.api.identity.domain.users.User
import com.api.identity.domain.workspaces.Workspace
import com.api.identity.shared.exception.EntityNotFoundException
import com.api.identity.domain.workspaces.DefaultWorkspaceRepository
import com.api.identity.domain.workspaces.DefaultWorkspaceDTO
import com.api.identity.domain.workspaces.WorkspaceRepository
import com.api.identity.application.apikeys.ApiService
import com.api.identity.application.users.UserService
import com.api.identity.application.workspaces.DefaultWorkspaceService
import com.api.identity.application.workspaces.WorkspaceMembershipService
import spock.lang.Specification

class DefaultWorkspaceServiceTest extends Specification {

    DefaultWorkspaceRepository defaultWorkspaceRepository = Mock(DefaultWorkspaceRepository)
    WorkspaceRepository workspaceRepository = Mock(WorkspaceRepository)
    WorkspaceMembershipService workspaceMembershipService = Mock(WorkspaceMembershipService)
    ApiService apiService = Mock(ApiService)
    UserService userService = Mock(UserService)

    DefaultWorkspaceService service = new DefaultWorkspaceService(
            defaultWorkspaceRepository, workspaceRepository, workspaceMembershipService, apiService, userService)

    def user = User.builder().id(1L).email("caller@example.com").build()
    def api = Api.builder().id(3L).name("api-movements").build()
    def workspace = Workspace.builder().id(10L).name("Casa").build()

    def "setDefault - creates the row for the caller and app after verifying membership"() {
        given:
        userService.getAuthenticatedUser() >> user
        apiService.getOrCreate("api-movements") >> api
        workspaceRepository.getReferenceById(10L) >> workspace
        defaultWorkspaceRepository.findByUserIdAndApiName(1L, "api-movements") >> Optional.empty()

        when:
        service.setDefault("api-movements", 10L)

        then:
        1 * workspaceMembershipService.verifyMembership(10L, 1L)
        1 * defaultWorkspaceRepository.save({ DefaultWorkspace d ->
            d.user == user && d.api == api && d.workspace == workspace })
    }

    def "setDefault - repoints the existing row instead of inserting a second one"() {
        given:
        def previous = Workspace.builder().id(99L).name("Trabajo").build()
        def existing = DefaultWorkspace.builder().id(7L).user(user).api(api).workspace(previous).build()
        userService.getAuthenticatedUser() >> user
        apiService.getOrCreate("api-movements") >> api
        workspaceRepository.getReferenceById(10L) >> workspace
        defaultWorkspaceRepository.findByUserIdAndApiName(1L, "api-movements") >> Optional.of(existing)

        when:
        service.setDefault("api-movements", 10L)

        then:
        1 * defaultWorkspaceRepository.save({ DefaultWorkspace d -> d.is(existing) && d.workspace == workspace })
    }

    def "setDefault - saves nothing when the caller is not a member of the workspace"() {
        given:
        userService.getAuthenticatedUser() >> user
        workspaceMembershipService.verifyMembership(10L, 1L) >> { throw new EntityNotFoundException("no miembro") }

        when:
        service.setDefault("api-movements", 10L)

        then:
        thrown(EntityNotFoundException)
        0 * defaultWorkspaceRepository.save(_)
    }

    def "getDefaults - returns every app's default of the authenticated user only"() {
        given:
        def rows = [new DefaultWorkspaceDTO("keep", 5L), new DefaultWorkspaceDTO("movements", 10L)]
        userService.getAuthenticatedUser() >> user

        when:
        def result = service.getDefaults(null)

        then:
        1 * defaultWorkspaceRepository.findDefaultsByUserId(1L) >> rows
        0 * defaultWorkspaceRepository.findDefaultsByUserIdAndApiName(*_)
        result == rows
    }

    def "getDefaults - filters by app when api is given"() {
        given:
        userService.getAuthenticatedUser() >> user

        when:
        def result = service.getDefaults("movements")

        then:
        1 * defaultWorkspaceRepository.findDefaultsByUserIdAndApiName(1L, "movements") >>
                [new DefaultWorkspaceDTO("movements", 10L)]
        0 * defaultWorkspaceRepository.findDefaultsByUserId(_)
        result == [new DefaultWorkspaceDTO("movements", 10L)]
    }

    def "getDefaults - blank api is treated as absent"() {
        given:
        userService.getAuthenticatedUser() >> user

        when:
        def result = service.getDefaults("  ")

        then:
        1 * defaultWorkspaceRepository.findDefaultsByUserId(1L) >> []
        result == []
    }

    def "getDefaults - empty list when the user has no defaults"() {
        given:
        userService.getAuthenticatedUser() >> user
        defaultWorkspaceRepository.findDefaultsByUserIdAndApiName(1L, "keep") >> []

        expect:
        service.getDefaults("keep") == []
    }
}
