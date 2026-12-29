package com.api.identity.controllers;

import com.api.identity.records.workspaces.RenameWorkspaceDTO;
import com.api.identity.records.audit.AuditLogDTO;
import com.api.identity.records.workspaces.AddWorkspaceRecord;
import com.api.identity.records.workspaces.DefaultWorkspaceDTO;
import com.api.identity.records.workspaces.SetDefaultWorkspaceDTO;
import com.api.identity.records.workspaces.WorkspaceAdded;
import com.api.identity.records.workspaces.WorkspaceDTO;
import com.api.identity.records.workspaces.WorkspaceMemberDTO;
import com.api.identity.records.workspaces.ChangeMemberRoleDTO;
import com.api.identity.records.workspaces.TransferOwnershipDTO;
import com.api.identity.services.api.SourceServiceResolver;
import com.api.identity.services.workspace.DefaultWorkspaceService;
import com.api.identity.services.workspace.WorkspaceAddService;
import com.api.identity.services.workspace.WorkspaceMembershipService;
import com.api.identity.services.workspace.WorkspaceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/v1/workspaces")
@Tag(name = "Workspaces", description = "API de workspaces")
@RequiredArgsConstructor
@Validated
public class WorkspaceController {

    private final WorkspaceAddService workspaceAddService;
    private final WorkspaceService workspaceService;
    private final WorkspaceMembershipService workspaceMembershipService;
    private final DefaultWorkspaceService defaultWorkspaceService;
    private final SourceServiceResolver sourceServiceResolver;

    @Operation(
            summary = "Crear workspaces para un usuario",
            description = "Crea en bloque los workspaces indicados para el usuario, registrándolo como OWNER de cada uno. "
                    + "Usado por otros servicios durante el onboarding.",
            responses = {
                    @ApiResponse(
                            responseCode = "201",
                            description = "Workspaces creados",
                            content = @Content(
                                    mediaType = "application/json",
                                    schema = @Schema(implementation = WorkspaceAdded.class)
                            )
                    ),
                    @ApiResponse(
                            responseCode = "400",
                            description = "Lista vacía, nombre en blanco o nombre repetido"
                    ),
                    @ApiResponse(
                            responseCode = "404",
                            description = "Usuario inexistente"
                    )
            }
    )
    @PostMapping()
    @ResponseStatus(HttpStatus.CREATED)
    public List<WorkspaceAdded> createWorkspaces(@Valid @RequestBody List<AddWorkspaceRecord> workspacesToAdd) {
        return workspaceAddService.createWorkspaces(workspacesToAdd);
    }

    @Operation(
            summary = "Definir el workspace por defecto",
            description = "Deja el workspace indicado como el workspace por defecto del usuario autenticado "
                    + "para la app que llama (claim 'app' del token). Reemplaza el anterior si existía.",
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Workspace por defecto actualizado"
                    ),
                    @ApiResponse(
                            responseCode = "400",
                            description = "Falta el id del workspace"
                    ),
                    @ApiResponse(
                            responseCode = "404",
                            description = "El usuario no pertenece al workspace indicado"
                    )
            }
    )
    @PutMapping("/default")
    @ResponseStatus(HttpStatus.OK)
    public void setDefaultWorkspace(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SetDefaultWorkspaceDTO dto) {
        defaultWorkspaceService.setDefault(sourceServiceResolver.resolve(jwt), dto.workspaceId());
    }

    @Operation(
            summary = "Obtener workspaces por defecto",
            description = "Devuelve los workspaces por defecto del usuario autenticado en cualquier app, no solo "
                    + "la que llama. Con el parámetro 'api' filtra por esa app; sin él devuelve uno por app.",
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Workspaces por defecto obtenidos",
                            content = @Content(
                                    mediaType = "application/json",
                                    schema = @Schema(implementation = DefaultWorkspaceDTO.class)
                            )
                    )
            }
    )
    @GetMapping("/defaults")
    @ResponseStatus(HttpStatus.OK)
    public List<DefaultWorkspaceDTO> getDefaultWorkspaces(@RequestParam(required = false) String api) {
        return defaultWorkspaceService.getDefaults(api);
    }

    @Operation(
            summary = "Obtener miembros de mis workspaces",
            description = "Devuelve todos los WorkspaceMember de los workspaces donde el usuario autenticado "
                    + "es owner o miembro. Cada elemento marca con metadata.isDefault cuál es el workspace "
                    + "por defecto del usuario para la app que llama (claim 'app' del token).",
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Miembros obtenidos",
                            content = @Content(
                                    mediaType = "application/json",
                                    schema = @Schema(implementation = WorkspaceMemberDTO.class)
                            )
                    )
            }
    )
    @GetMapping("/members")
    @ResponseStatus(HttpStatus.OK)
    public List<WorkspaceMemberDTO> getWorkspaceMembers(@AuthenticationPrincipal Jwt jwt) {
        return workspaceService.getWorkspaceMembers(sourceServiceResolver.resolve(jwt));
    }

    @Operation(
            summary = "Verificar pertenencia a un workspace",
            description = "Verifica que el usuario indicado pertenezca al workspace indicado. "
                    + "Usado por otros servicios para validar autorización.",
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "El usuario pertenece al workspace"
                    ),
                    @ApiResponse(
                            responseCode = "404",
                            description = "El usuario no pertenece al workspace indicado"
                    )
            }
    )
    @GetMapping("/{workspaceId}/members/{userId}")
    @ResponseStatus(HttpStatus.OK)
    public void verifyMembership(@PathVariable Long workspaceId, @PathVariable Long userId) {
        workspaceMembershipService.verifyMembership(workspaceId, userId);
    }

    @Operation(
            summary = "Obtener workspace por id",
            description = "Devuelve los datos del workspace indicado.",
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Workspace obtenido",
                            content = @Content(
                                    mediaType = "application/json",
                                    schema = @Schema(implementation = WorkspaceDTO.class)
                            )
                    ),
                    @ApiResponse(
                            responseCode = "404",
                            description = "Workspace inexistente"
                    )
            }
    )
    @GetMapping("/{workspaceId}")
    @ResponseStatus(HttpStatus.OK)
    public WorkspaceDTO getWorkspaceById(@PathVariable Long workspaceId) {
        return workspaceService.getWorkspaceDTOById(workspaceId);
    }

    @Operation(
            summary = "Salir de un workspace",
            description = "El usuario autenticado abandona el workspace indicado. Si es el OWNER, la titularidad "
                    + "pasa automáticamente a otro miembro (usar el endpoint de transferir titularidad para elegir "
                    + "a quién explícitamente). Si era el último miembro, el workspace queda desactivado.",
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "El usuario salió del workspace"
                    ),
                    @ApiResponse(
                            responseCode = "404",
                            description = "El usuario no pertenece al workspace indicado"
                    )
            }
    )
    @DeleteMapping("/{workspaceId}")
    @ResponseStatus(HttpStatus.OK)
    public void leaveWorkspace(@PathVariable Long workspaceId) {
        workspaceService.leaveWorkspace(workspaceId);
    }

    @Operation(
            summary = "Transferir la titularidad de un workspace",
            description = "Convierte al usuario indicado en el nuevo OWNER del workspace. Requiere que quien invoca "
                    + "sea el OWNER actual o tenga el rol global ROLE_ADMIN; si quien invoca era OWNER, pasa a "
                    + "COLLABORATOR.",
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Titularidad transferida"
                    ),
                    @ApiResponse(
                            responseCode = "403",
                            description = "Quien invoca no es OWNER ni administrador, o intenta transferirse la titularidad a sí mismo"
                    ),
                    @ApiResponse(
                            responseCode = "404",
                            description = "El usuario indicado no pertenece al workspace"
                    )
            }
    )
    @PatchMapping("/{workspaceId}/transfer-ownership")
    @ResponseStatus(HttpStatus.OK)
    public void transferOwnership(@PathVariable Long workspaceId, @Valid @RequestBody TransferOwnershipDTO dto) {
        workspaceService.transferOwnership(workspaceId, dto.newOwnerUserId());
    }

    @Operation(
            summary = "Eliminar un miembro de un workspace",
            description = "Elimina al usuario indicado del workspace. Requiere que quien invoca sea OWNER del workspace, "
                    + "o tenga el rol global ROLE_ADMIN. Si un administrador elimina al OWNER, el administrador pasa "
                    + "a ser el nuevo OWNER del workspace.",
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Miembro eliminado"
                    ),
                    @ApiResponse(
                            responseCode = "403",
                            description = "Quien invoca no es OWNER ni administrador, o intenta eliminarse a sí mismo"
                    ),
                    @ApiResponse(
                            responseCode = "404",
                            description = "El usuario indicado no pertenece al workspace"
                    )
            }
    )
    @DeleteMapping("/{workspaceId}/members/{userId}")
    @ResponseStatus(HttpStatus.OK)
    public void removeMember(@PathVariable Long workspaceId, @PathVariable Long userId) {
        workspaceService.removeMember(workspaceId, userId);
    }

    @Operation(
            summary = "Cambiar el rol de un miembro",
            description = "Cambia el rol (COLLABORATOR/READ_ONLY) de un miembro que ya está en el workspace. "
                    + "No sirve para asignar ni para cambiar el rol de un OWNER — para eso usá "
                    + "transferir titularidad. Requiere que quien invoca sea el OWNER del workspace o tenga "
                    + "el rol global ROLE_ADMIN.",
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Rol actualizado"
                    ),
                    @ApiResponse(
                            responseCode = "403",
                            description = "Quien invoca no es OWNER ni administrador, intenta cambiar su propio rol, "
                                    + "intenta asignar OWNER, o el usuario indicado ya es OWNER"
                    ),
                    @ApiResponse(
                            responseCode = "404",
                            description = "El usuario indicado no pertenece al workspace"
                    )
            }
    )
    @PatchMapping("/{workspaceId}/members/{userId}/role")
    @ResponseStatus(HttpStatus.OK)
    public void changeMemberRole(@PathVariable Long workspaceId, @PathVariable Long userId,
                                  @Valid @RequestBody ChangeMemberRoleDTO dto) {
        workspaceService.changeMemberRole(workspaceId, userId, dto.newRole());
    }

    @Operation(
            summary = "Auditoría del workspace",
            description = "Lista quién invitó, aceptó/rechazó, entró o salió del workspace, más reciente primero. "
                    + "Requiere ser OWNER o COLLABORATOR del workspace.",
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Auditoría obtenida",
                            content = @Content(
                                    mediaType = "application/json",
                                    schema = @Schema(implementation = AuditLogDTO.class)
                            )
                    ),
                    @ApiResponse(
                            responseCode = "403",
                            description = "El usuario es READ_ONLY en el workspace"
                    ),
                    @ApiResponse(
                            responseCode = "404",
                            description = "El usuario no pertenece al workspace indicado"
                    )
            }
    )
    @GetMapping("/{workspaceId}/audit-log")
    @ResponseStatus(HttpStatus.OK)
    public List<AuditLogDTO> getWorkspaceAuditLog(@PathVariable Long workspaceId) {
        return workspaceService.getWorkspaceAuditLog(workspaceId);
    }

    @Operation(summary = "Renames a workspace; only its OWNER or an administrator")
    @PatchMapping("/{workspaceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void renameWorkspace(@PathVariable Long workspaceId, @Valid @RequestBody RenameWorkspaceDTO dto) {
        workspaceService.renameWorkspace(workspaceId, dto.name());
    }
}
