package com.api.identity.application.workspaces;

import com.api.identity.infrastructure.workspaces.WorkspaceMembershipEventPublisher;
import com.api.identity.domain.users.User;
import com.api.identity.domain.workspaces.WorkspaceMember;
import com.api.identity.domain.audit.AuditAction;
import com.api.identity.domain.users.UserRole;
import com.api.identity.domain.workspaces.WorkspaceRole;
import com.api.identity.event.workspaces.MemberRemovedEvent;
import com.api.identity.shared.exception.EntityAlreadyExistsException;
import com.api.identity.shared.exception.EntityNotFoundException;
import com.api.identity.shared.exception.PermissionDeniedException;
import com.api.identity.shared.logging.CorrelationIdHolder;
import com.api.identity.domain.workspaces.DefaultWorkspaceRepository;
import com.api.identity.domain.workspaces.WorkspaceMemberRepository;
import com.api.identity.domain.workspaces.WorkspaceRepository;
import com.api.identity.application.audit.AuditLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class WorkspaceMembershipService {

    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final WorkspaceRepository workspaceRepository;
    private final AuditLogService auditLogService;
    private final WorkspaceMembershipEventPublisher workspaceMembershipEventPublisher;
    private final DefaultWorkspaceRepository defaultWorkspaceRepository;

    @Transactional(readOnly = true)
    public void verifyMembership(Long workspaceId, Long userId) {
        if (!workspaceMemberRepository.existsByWorkspaceIdAndUserId(workspaceId, userId)) {
            throw new EntityNotFoundException("El usuario no pertenece al workspace indicado");
        }
    }

    @Transactional(readOnly = true)
    public void verifyCanInvite(Long workspaceId, User actor) {
        this.requireAtLeastCollaborator(workspaceId, actor,
                "Los miembros de solo lectura no pueden invitar a otros usuarios");
    }

    @Transactional(readOnly = true)
    public void verifyCanViewAuditLog(Long workspaceId, User actor) {
        this.requireAtLeastCollaborator(workspaceId, actor,
                "Los miembros de solo lectura no pueden ver la auditoría del workspace");
    }

    /** ROLE_ADMIN puede invitar/ver auditoría en cualquier workspace, sea o no miembro — mismo
     * bypass que ya tienen removeMembership/transferOwnership. Sin esto, un administrador
     * gestionando workspaces ajenos desde fe-identity (donde lo normal es NO ser miembro del
     * workspace que está administrando) se encontraba con un 404 acá. */
    private void requireAtLeastCollaborator(Long workspaceId, User actor, String deniedMessage) {
        if (actor.getUserRoles().contains(UserRole.ROLE_ADMIN)) {
            return;
        }

        WorkspaceRole role = workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, actor.getId())
                .orElseThrow(() -> new EntityNotFoundException("El usuario no pertenece al workspace indicado"))
                .getRole();

        if (role == WorkspaceRole.READ_ONLY) {
            throw new PermissionDeniedException(deniedMessage);
        }
    }

    /** El rol viene de la invitación que el usuario aceptó (ver WorkspaceInvitationService) — quien
     * invita elige si el nuevo miembro entra como COLLABORATOR o READ_ONLY. OWNER nunca llega
     * acá: no se puede invitar directamente como OWNER, solo transferOwnership lo asigna. */
    public void addMembership(Long workspaceId, User user, WorkspaceRole role) {
        if (workspaceMemberRepository.existsByWorkspaceIdAndUserId(workspaceId, user.getId())) {
            throw new EntityAlreadyExistsException("El usuario ya pertenece al workspace indicado");
        }
        var workspace = workspaceRepository.findById(workspaceId).orElseThrow(() -> new EntityNotFoundException("El workspace no existe"));
        workspaceMemberRepository.save(WorkspaceMember.builder()
                .workspace(workspace)
                        .joinedAt(LocalDateTime.now())
                        .user(user)
                        .role(role)
                .build());
        auditLogService.record(workspace, AuditAction.MEMBER_JOINED, user, null);
        log.debug("Se agrego el usuario {} al workspace {} con rol {}", user.getEmail(), workspaceId, role);
    }

    public void removeMembership(Long workspaceId, User actor, Long targetUserId) {
        if (actor.getId().equals(targetUserId)) {
            throw new PermissionDeniedException("No podés eliminarte a vos mismo del workspace; usá el endpoint para salir del workspace");
        }

        var targetMembership = workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, targetUserId)
                .orElseThrow(() -> new EntityNotFoundException("El usuario no pertenece al workspace indicado"));

        boolean isAdmin = actor.getUserRoles().contains(UserRole.ROLE_ADMIN);
        var actorMembership = workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, actor.getId());
        boolean isOwner = actorMembership.map(m -> m.getRole() == WorkspaceRole.OWNER).orElse(false);

        if (!isOwner && !isAdmin) {
            throw new PermissionDeniedException("Solo el OWNER del workspace o un administrador pueden eliminar miembros");
        }

        var workspace = targetMembership.getWorkspace();
        boolean removingOwner = targetMembership.getRole() == WorkspaceRole.OWNER;

        workspaceMemberRepository.delete(targetMembership);
        defaultWorkspaceRepository.deleteByUserIdAndWorkspaceId(targetUserId, workspaceId);
        auditLogService.record(workspace, AuditAction.MEMBER_REMOVED, actor, targetMembership.getUser());
        workspaceMembershipEventPublisher.publishMemberRemoved(new MemberRemovedEvent(
                workspace.getId(), workspace.getName(), actor.getEmail(),
                targetMembership.getUser().getEmail(), LocalDateTime.now(), CorrelationIdHolder.current()));
        log.info("Usuario {} eliminó a {} del workspace {}", actor.getEmail(), targetMembership.getUser().getEmail(), workspaceId);

        if (removingOwner && isAdmin) {
            if (actorMembership.isPresent()) {
                var membership = actorMembership.get();
                membership.setRole(WorkspaceRole.OWNER);
                workspaceMemberRepository.save(membership);
            } else {
                workspaceMemberRepository.save(WorkspaceMember.builder()
                        .workspace(workspace)
                        .user(actor)
                        .role(WorkspaceRole.OWNER)
                        .joinedAt(LocalDateTime.now())
                        .build());
            }
            log.info("El administrador {} pasó a ser OWNER del workspace {} tras eliminar al owner anterior", actor.getEmail(), workspaceId);
        }
    }

    public void transferOwnership(Long workspaceId, User actor, Long newOwnerUserId) {
        boolean isAdmin = actor.getUserRoles().contains(UserRole.ROLE_ADMIN);
        var actorMembership = workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, actor.getId());
        boolean isOwner = actorMembership.map(m -> m.getRole() == WorkspaceRole.OWNER).orElse(false);

        if (!isOwner && !isAdmin) {
            throw new PermissionDeniedException("Solo el OWNER del workspace o un administrador pueden transferir la titularidad");
        }

        if (actor.getId().equals(newOwnerUserId)) {
            throw new PermissionDeniedException("No podés transferirte la titularidad a vos mismo");
        }

        var newOwnerMembership = workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, newOwnerUserId)
                .orElseThrow(() -> new EntityNotFoundException("El usuario indicado no pertenece al workspace"));

        var workspace = newOwnerMembership.getWorkspace();

        // Degrada al OWNER actual del workspace, no a la membresía del actor — si quien transfiere
        // es un ROLE_ADMIN que no es el OWNER (o ni siquiera es miembro), degradar solo la membresía
        // del actor dejaba al OWNER anterior intacto y el workspace terminaba con dos OWNERs.
        workspaceMemberRepository.findByWorkspaceIdAndRole(workspaceId, WorkspaceRole.OWNER)
                .filter(currentOwner -> !currentOwner.getId().equals(newOwnerMembership.getId()))
                .ifPresent(currentOwner -> {
                    currentOwner.setRole(WorkspaceRole.COLLABORATOR);
                    workspaceMemberRepository.save(currentOwner);
                });

        newOwnerMembership.setRole(WorkspaceRole.OWNER);
        workspaceMemberRepository.save(newOwnerMembership);

        auditLogService.record(workspace, AuditAction.OWNERSHIP_TRANSFERRED, actor, newOwnerMembership.getUser());
        log.info("Usuario {} transfirió la titularidad del workspace {} a {}",
                actor.getEmail(), workspaceId, newOwnerMembership.getUser().getEmail());
    }

    /** Cambia el rol (COLLABORATOR/READ_ONLY) de un miembro que ya está en el workspace. OWNER
     * queda deliberadamente fuera de acá en los dos sentidos — ni se puede ASIGNAR (eso lo hace
     * transferOwnership, que además degrada al OWNER anterior) ni se puede CAMBIAR el rol de quien
     * ya es OWNER (mismo motivo: dejaría el workspace sin dueño si no se degrada a alguien más). */
    public void changeRole(Long workspaceId, User actor, Long targetUserId, WorkspaceRole newRole) {
        if (actor.getId().equals(targetUserId)) {
            throw new PermissionDeniedException("No podés cambiar tu propio rol");
        }

        if (newRole == WorkspaceRole.OWNER) {
            throw new PermissionDeniedException("Para asignar OWNER usá transferir titularidad, no este endpoint");
        }

        var targetMembership = workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, targetUserId)
                .orElseThrow(() -> new EntityNotFoundException("El usuario no pertenece al workspace indicado"));

        if (targetMembership.getRole() == WorkspaceRole.OWNER) {
            throw new PermissionDeniedException("El OWNER no puede degradarse por acá — transferí la titularidad primero");
        }

        boolean isAdmin = actor.getUserRoles().contains(UserRole.ROLE_ADMIN);
        var actorMembership = workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, actor.getId());
        boolean isOwner = actorMembership.map(m -> m.getRole() == WorkspaceRole.OWNER).orElse(false);

        if (!isOwner && !isAdmin) {
            throw new PermissionDeniedException("Solo el OWNER del workspace o un administrador pueden cambiar roles");
        }

        targetMembership.setRole(newRole);
        workspaceMemberRepository.save(targetMembership);

        auditLogService.record(targetMembership.getWorkspace(), AuditAction.MEMBER_ROLE_CHANGED, actor, targetMembership.getUser(), newRole);
        log.info("Usuario {} cambió el rol de {} a {} en el workspace {}",
                actor.getEmail(), targetMembership.getUser().getEmail(), newRole, workspaceId);
    }
}
