package com.api.identity.application.workspaces;

import com.api.identity.domain.workspaces.WorkspaceInvitation;
import com.api.identity.dto.workspaces.WorkspaceInvitationDTO;
import com.api.identity.dto.workspaces.WorkspaceSentInvitationDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface WorkspaceInvitationMapper {

    @Mapping(target = "workspaceId", source = "workspace.id")
    @Mapping(target = "workspaceName", source = "workspace.name")
    @Mapping(target = "invitedByEmail", source = "invitedBy.email")
    @Mapping(target = "expired", expression = "java(workspaceInvitation.getExpiresAt().isBefore(java.time.LocalDateTime.now()))")
    WorkspaceInvitationDTO toDTO(WorkspaceInvitation workspaceInvitation);

    List<WorkspaceInvitationDTO> toDTO(List<WorkspaceInvitation> workspaceInvitations);

    @Mapping(target = "workspaceId", source = "workspace.id")
    @Mapping(target = "workspaceName", source = "workspace.name")
    @Mapping(target = "invitedUserEmail", source = "invitedUser.email")
    @Mapping(target = "expired", expression = "java(workspaceInvitation.getExpiresAt().isBefore(java.time.LocalDateTime.now()))")
    WorkspaceSentInvitationDTO toSentDTO(WorkspaceInvitation workspaceInvitation);

    List<WorkspaceSentInvitationDTO> toSentDTO(List<WorkspaceInvitation> workspaceInvitations);
}
