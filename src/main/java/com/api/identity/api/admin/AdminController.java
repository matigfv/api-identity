package com.api.identity.api.admin;

import com.api.identity.dto.admin.AdminSummaryDTO;
import com.api.identity.dto.admin.AdminUserSummaryDTO;
import com.api.identity.dto.admin.AdminWorkspaceSummaryDTO;
import com.api.identity.application.admin.AdminSummaryService;
import com.api.identity.application.system.ServiceStatusService;
import com.api.identity.dto.admin.ServiceStatusDTO;
import com.api.identity.application.users.UserService;
import com.api.identity.application.workspaces.WorkspaceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/v1/admin")
@Tag(name = "Admin", description = "Endpoints administrativos — requieren ROLE_ADMIN")
public class AdminController {

    private final UserService userService;
    private final WorkspaceService workspaceService;
    private final AdminSummaryService adminSummaryService;
    private final ServiceStatusService serviceStatusService;

    @Operation(summary = "Estado y versión de cada servicio de la instancia")
    @GetMapping("/services")
    public List<ServiceStatusDTO> listServices() {
        return serviceStatusService.statuses(Instant.now());
    }

    @Operation(
            summary = "Listar todos los usuarios y sus workspaces",
            description = "Devuelve todos los usuarios de la instancia, cada uno con los workspaces "
                    + "activos a los que pertenece y su rol en cada uno. No existe otra forma de ver esto "
                    + "hoy: GET /v1/users necesita ids de antemano y GET /v1/workspaces/members solo "
                    + "devuelve los workspaces del usuario autenticado.",
            responses = @ApiResponse(
                    responseCode = "200",
                    description = "Usuarios obtenidos",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = AdminUserSummaryDTO.class)
                    )
            )
    )
    @GetMapping("/users")
    public List<AdminUserSummaryDTO> listUsers() {
        return userService.listAllUsersWithWorkspaces();
    }

    @Operation(
            summary = "Listar todos los workspaces y sus miembros",
            description = "Devuelve todos los workspaces activos de la instancia, cada uno con sus "
                    + "miembros y el rol de cada uno — la contracara de GET /v1/admin/users.",
            responses = @ApiResponse(
                    responseCode = "200",
                    description = "Workspaces obtenidos",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = AdminWorkspaceSummaryDTO.class)
                    )
            )
    )
    @GetMapping("/workspaces")
    public List<AdminWorkspaceSummaryDTO> listWorkspaces() {
        return workspaceService.listAllWorkspacesWithMembers();
    }

    @Operation(
            summary = "Números agregados de la instancia",
            description = "Totales para la portada del panel admin: usuarios, workspaces activos, "
                    + "workspaces creados este mes e invitaciones pendientes en toda la instancia.",
            responses = @ApiResponse(
                    responseCode = "200",
                    description = "Resumen obtenido",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = AdminSummaryDTO.class)
                    )
            )
    )
    @GetMapping("/summary")
    public AdminSummaryDTO getSummary() {
        return adminSummaryService.getSummary();
    }
}
