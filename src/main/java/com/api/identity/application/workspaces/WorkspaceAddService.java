package com.api.identity.application.workspaces;

import org.springframework.transaction.annotation.Isolation;
import com.api.identity.domain.users.User;
import com.api.identity.domain.workspaces.Workspace;
import com.api.identity.domain.workspaces.WorkspaceMember;
import com.api.identity.domain.workspaces.WorkspaceRole;
import com.api.identity.shared.exception.BusinessException;
import com.api.identity.dto.workspaces.AddWorkspaceRecord;
import com.api.identity.dto.workspaces.WorkspaceAdded;
import com.api.identity.domain.workspaces.WorkspaceRepository;
import com.api.identity.application.users.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class WorkspaceAddService {

    private final WorkspaceRepository workspaceRepository;
    private final UserService userService;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public List<WorkspaceAdded> createWorkspaces(List<AddWorkspaceRecord> workspacesToAdd) {
        var owner = userService.getAuthenticatedUser();
        var names = this.sanitizeNames(workspacesToAdd);

        var existing = this.lockAndFindOwned(owner, names);
        if (!existing.isEmpty()) {
            var existingNames = existing.stream()
                    .map(Workspace::getName)
                    .collect(Collectors.joining(", "));
            throw new BusinessException("Ya existe un workspace con ese nombre: " + existingNames);
        }

        return this.save(owner, names);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public List<WorkspaceAdded> createMissingWorkspaces(List<AddWorkspaceRecord> workspacesToAdd) {
        var owner = userService.getAuthenticatedUser();
        var names = this.sanitizeNames(workspacesToAdd);
        var existing = this.lockAndFindOwned(owner, names);

        var reused = new ArrayList<WorkspaceAdded>();
        var missing = new ArrayList<String>();
        names.forEach(name -> existing.stream()
                .filter(workspace -> Strings.CI.equals(workspace.getName(), name))
                .findFirst()
                .ifPresentOrElse(
                        workspace -> reused.add(new WorkspaceAdded(workspace.getId(), name)),
                        () -> missing.add(name)));

        reused.addAll(this.save(owner, missing));
        return reused;
    }

    private List<String> sanitizeNames(List<AddWorkspaceRecord> workspacesToAdd) {
        if (workspacesToAdd.isEmpty()) {
            throw new BusinessException("Debe indicar al menos un workspace a crear");
        }

        var names = workspacesToAdd
                .stream()
                .map(AddWorkspaceRecord::description)
                .map(this::sanitizeName)
                .toList();

        if (names.stream().distinct().count() != names.size()) {
            throw new BusinessException("Hay workspaces con nombre repetido en la solicitud");
        }
        return names;
    }

    private List<Workspace> lockAndFindOwned(User owner, List<String> names) {
        workspaceRepository.lockOwner(owner.getId());
        return workspaceRepository.findByOwnerIdAndNameIn(owner.getId(), names, WorkspaceRole.OWNER);
    }

    private List<WorkspaceAdded> save(User owner, List<String> names) {
        var workspacesTobeAdded = names.stream()
                .map(name -> this.buildWorkspace(name, owner))
                .toList();

        return workspaceRepository.saveAll(workspacesTobeAdded).stream()
                .map(workspace -> new WorkspaceAdded(workspace.getId(), workspace.getName()))
                .toList();
    }

    private String sanitizeName(String description) {
        if (StringUtils.isBlank(description)) {
            throw new BusinessException("La descripción del workspace no puede estar vacía");
        }
        var name = description.strip();
        if ("default".equalsIgnoreCase(name) && !"DEFAULT".equals(name)) {
            throw new BusinessException("Ese nombre no está permitido");
        }
        return name;
    }

    private Workspace buildWorkspace(String name, User owner) {
        var workspace = Workspace.builder()
                .name(name)
                .build();

        workspace.getMembers().add(WorkspaceMember.builder()
                .user(owner)
                .workspace(workspace)
                .role(WorkspaceRole.OWNER)
                .build());

        return workspace;
    }

}
