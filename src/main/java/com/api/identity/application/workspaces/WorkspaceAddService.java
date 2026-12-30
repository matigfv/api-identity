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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        if (workspacesToAdd.isEmpty()) {
            throw new BusinessException("Debe indicar al menos un workspace a crear");
        }

        var owner = userService.getAuthenticatedUser();

        var names = workspacesToAdd
                .stream()
                .map(AddWorkspaceRecord::description)
                .map(this::sanitizeName)
                .toList();

        workspaceRepository.lockOwner(owner.getId());
        this.verifyNoDuplicates(owner, names);

        var workspacesTobeAdded = names.stream()
                .map(name -> this.buildWorkspace(name, owner))
                .toList();

        return workspaceRepository.saveAll(workspacesTobeAdded).stream()
                .map(workspace -> new WorkspaceAdded(workspace.getId(), workspace.getName()))
                .toList();
    }



    private String sanitizeName(String description) {
        if (description == null || description.isBlank()) {
            throw new BusinessException("La descripción del workspace no puede estar vacía");
        }
        var name = description.strip();
        // api-movements and api-keep onboarding create exactly "DEFAULT"; any other spelling is reserved.
        if ("default".equalsIgnoreCase(name) && !"DEFAULT".equals(name)) {
            throw new BusinessException("Ese nombre no está permitido");
        }
        return name;
    }

    private void verifyNoDuplicates(User owner, List<String> names) {
        var distinctNames = names.stream().distinct().count();
        if (distinctNames != names.size()) {
            throw new BusinessException("Hay workspaces con nombre repetido en la solicitud");
        }

        var existing = workspaceRepository.findByOwnerIdAndNameIn(owner.getId(), names, WorkspaceRole.OWNER);
        if (!existing.isEmpty()) {
            var existingNames = existing.stream()
                    .map(Workspace::getName)
                    .collect(Collectors.joining(", "));
            throw new BusinessException("Ya existe un workspace con ese nombre: " + existingNames);
        }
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
