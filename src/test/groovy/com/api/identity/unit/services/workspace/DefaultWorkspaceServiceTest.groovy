package com.api.identity.unit.services.workspace

import com.api.identity.entities.Api
import com.api.identity.entities.DefaultWorkspace
import com.api.identity.entities.User
import com.api.identity.entities.Workspace
import com.api.identity.exceptions.EntityNotFoundException
import com.api.identity.repositories.DefaultWorkspaceRepository
import com.api.identity.repositories.WorkspaceRepository
import com.api.identity.services.api.ApiService
import com.api.identity.services.user.UserService
import com.api.identity.services.workspace.DefaultWorkspaceService
import com.api.identity.services.workspace.WorkspaceMembershipService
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

    def "getDefaultWorkspaceId - returns the workspace id stored for the user and app"() {
        given:
        defaultWorkspaceRepository.findByUserIdAndApiName(1L, "api-movements") >>
                Optional.of(DefaultWorkspace.builder().user(user).api(api).workspace(workspace).build())

        expect:
        service.getDefaultWorkspaceId(1L, "api-movements") == 10L
    }

    def "getDefaultWorkspaceId - returns null when the user has no default for the app"() {
        given:
        defaultWorkspaceRepository.findByUserIdAndApiName(1L, "api-keep") >> Optional.empty()

        expect:
        service.getDefaultWorkspaceId(1L, "api-keep") == null
    }
}
