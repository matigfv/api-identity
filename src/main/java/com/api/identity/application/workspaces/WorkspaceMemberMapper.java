package com.api.identity.application.workspaces;

import com.api.identity.domain.workspaces.WorkspaceMember;
import com.api.identity.dto.workspaces.WorkspaceMemberDTO;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class WorkspaceMemberMapper {

    public List<WorkspaceMemberDTO> toDTO(List<WorkspaceMember> workspaceMembers, Long userId, Long defaultWorkspaceId) {
        return workspaceMembers.stream()
                .collect(Collectors.groupingBy(m -> m.getWorkspace().getId(), LinkedHashMap::new, Collectors.toList()))
                .values().stream()
                .map(members -> toWorkspaceMemberDTO(members, userId, defaultWorkspaceId))
                .toList();
    }

    private WorkspaceMemberDTO toWorkspaceMemberDTO(List<WorkspaceMember> members, Long userId, Long defaultWorkspaceId) {
        var self = members.stream()
                .filter(m -> m.getUser().getId().equals(userId))
                .findFirst()
                .orElseGet(() -> members.get(0));
        var workspace = self.getWorkspace();

        return new WorkspaceMemberDTO(
                self.getId(),
                workspace.getId(),
                workspace.getName(),
                new WorkspaceMemberDTO.Metadata(
                        members.stream()
                                .map(m -> new WorkspaceMemberDTO.MemberDetail(
                                        m.getUser().getId(), m.getUser().getEmail(), m.getRole()))
                                .toList(),
                        self.getRole(),
                        self.getJoinedAt(),
                        workspace.getId().equals(defaultWorkspaceId)));
    }
}
