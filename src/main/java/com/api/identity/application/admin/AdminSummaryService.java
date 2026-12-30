package com.api.identity.application.admin;

import com.api.identity.domain.workspaces.InvitationStatus;
import com.api.identity.dto.admin.AdminSummaryDTO;
import com.api.identity.domain.users.UserRepository;
import com.api.identity.domain.workspaces.WorkspaceInvitationRepository;
import com.api.identity.domain.workspaces.WorkspaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class AdminSummaryService {

    private static final String HIDDEN_WORKSPACE_NAME = "default";

    private final UserRepository userRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceInvitationRepository workspaceInvitationRepository;

    @Transactional(readOnly = true)
    public AdminSummaryDTO getSummary() {
        var startOfMonth = LocalDate.now().withDayOfMonth(1).atStartOfDay();

        return new AdminSummaryDTO(
                userRepository.count(),
                workspaceRepository.countByIsActiveTrueAndNameNotIgnoreCase(HIDDEN_WORKSPACE_NAME),
                workspaceRepository.countByIsActiveTrueAndNameNotIgnoreCaseAndCreatedAtGreaterThanEqual(
                        HIDDEN_WORKSPACE_NAME, startOfMonth),
                workspaceInvitationRepository.countByStatus(InvitationStatus.PENDING));
    }
}
