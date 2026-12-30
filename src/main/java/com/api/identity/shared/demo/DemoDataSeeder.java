package com.api.identity.shared.demo;

import com.api.identity.domain.users.User;
import com.api.identity.domain.workspaces.Workspace;
import com.api.identity.domain.workspaces.WorkspaceMember;
import com.api.identity.domain.users.UserRole;
import com.api.identity.domain.users.UserType;
import com.api.identity.domain.workspaces.WorkspaceRole;
import com.api.identity.domain.users.UserRepository;
import com.api.identity.domain.workspaces.WorkspaceMemberRepository;
import com.api.identity.domain.workspaces.WorkspaceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Component
@Profile("demo")
@Slf4j
@RequiredArgsConstructor
public class DemoDataSeeder implements ApplicationRunner {

    static final long DEMO_WORKSPACE_ID = 1L;

    private static final String DEMO_EMAIL = "demo@example.com";
    private static final String DEMO_GIVEN_NAME = "Demo";
    private static final String DEMO_FAMILY_NAME = "User";
    private static final String DEMO_WORKSPACE_NAME = "Demo Workspace";

    private final JdbcTemplate jdbcTemplate;
    private final UserRepository userRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        var user = findOrCreateDemoUser();
        var workspace = findOrCreateDemoWorkspace();
        var membershipCreated = ensureDemoMembership(workspace, user);

        log.info(
                "Demo profile seed ready — user='{}' (id={}), workspace id={}, membership {}",
                user.getEmail(), user.getId(), workspace.getId(),
                membershipCreated ? "created" : "already existed");
    }

    private User findOrCreateDemoUser() {
        return userRepository.findByEmail(DEMO_EMAIL).orElseGet(() -> {
            var created = userRepository.save(User.builder()
                    .email(DEMO_EMAIL)
                    .givenName(DEMO_GIVEN_NAME)
                    .familyName(DEMO_FAMILY_NAME)
                    .userType(UserType.PERSONAL)
                    .userRoles(Set.of(UserRole.ROLE_FAMILY))
                    .build());
            log.info("Demo profile: created demo user '{}' (id={})", DEMO_EMAIL, created.getId());
            return created;
        });
    }

    private Workspace findOrCreateDemoWorkspace() {
        return workspaceRepository.findById(DEMO_WORKSPACE_ID)
                .orElseGet(this::insertDemoWorkspaceWithFixedId);
    }

    private Workspace insertDemoWorkspaceWithFixedId() {
        jdbcTemplate.update(
                "INSERT INTO workspaces (id, name, created_at, is_active) VALUES (?, ?, NOW(), TRUE)",
                DEMO_WORKSPACE_ID, DEMO_WORKSPACE_NAME);
        log.info("Demo profile: created demo workspace id={}", DEMO_WORKSPACE_ID);

        return workspaceRepository.findById(DEMO_WORKSPACE_ID)
                .orElseThrow(() -> new IllegalStateException(
                        "Failed to seed demo workspace id=" + DEMO_WORKSPACE_ID));
    }

    private boolean ensureDemoMembership(Workspace workspace, User user) {
        if (workspaceMemberRepository.existsByWorkspaceIdAndUserId(workspace.getId(), user.getId())) {
            return false;
        }

        workspaceMemberRepository.save(WorkspaceMember.builder()
                .workspace(workspace)
                .user(user)
                .role(WorkspaceRole.OWNER)
                .build());
        return true;
    }
}
