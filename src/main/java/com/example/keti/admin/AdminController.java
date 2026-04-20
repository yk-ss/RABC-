package com.example.keti.admin;

import com.example.keti.admin.dto.*;
import com.example.keti.common.ApiResponse;
import com.example.keti.entity.SysMenu;
import com.example.keti.entity.SysRole;
import com.example.keti.entity.SysSystem;
import com.example.keti.entity.SysUser;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/users")
    @PreAuthorize("hasAuthority('sys:user:view')")
    public ApiResponse<List<UserAdminItem>> listUsers() {
        return ApiResponse.ok(adminService.listUsers());
    }

    @GetMapping("/users/page")
    @PreAuthorize("hasAuthority('sys:user:view')")
    public ApiResponse<AdminPageResult<UserAdminItem>> listUsersPage(
            @RequestParam(name = "username", required = false) String username,
            @RequestParam(name = "nickname", required = false) String nickname,
            @RequestParam(name = "status", required = false) Integer status,
            @RequestParam(name = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(name = "size", required = false, defaultValue = "10") Integer size,
            @RequestParam(name = "sortBy", required = false, defaultValue = "id") String sortBy,
            @RequestParam(name = "sortDir", required = false, defaultValue = "asc") String sortDir) {
        return ApiResponse.ok(adminService.listUsersPage(username, nickname, status, page, size, sortBy, sortDir));
    }

    @PostMapping("/users")
    @PreAuthorize("hasAuthority('sys:user:edit')")
    public ApiResponse<SysUser> createUser(@Valid @RequestBody UserAdminRequest request) {
        return ApiResponse.ok(adminService.createUser(request));
    }

    @PutMapping("/users/{id}")
    @PreAuthorize("hasAuthority('sys:user:edit')")
    public ApiResponse<SysUser> updateUser(@PathVariable Long id,
                                           @Valid @RequestBody UserAdminRequest request) {
        return ApiResponse.ok(adminService.updateUser(id, request));
    }

    @DeleteMapping("/users/{id}")
    @PreAuthorize("hasAuthority('sys:user:edit')")
    public ApiResponse<String> deleteUser(@PathVariable Long id) {
        adminService.deleteUser(id);
        return ApiResponse.ok("删除成功");
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('sys:role:view')")
    public ApiResponse<List<SysRole>> listRoles() {
        return ApiResponse.ok(adminService.listRoles());
    }

    @GetMapping("/roles/page")
    @PreAuthorize("hasAuthority('sys:role:view')")
    public ApiResponse<AdminPageResult<SysRole>> listRolesPage(
            @RequestParam(name = "roleCode", required = false) String roleCode,
            @RequestParam(name = "roleName", required = false) String roleName,
            @RequestParam(name = "status", required = false) Integer status,
            @RequestParam(name = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(name = "size", required = false, defaultValue = "10") Integer size,
            @RequestParam(name = "sortBy", required = false, defaultValue = "id") String sortBy,
            @RequestParam(name = "sortDir", required = false, defaultValue = "asc") String sortDir) {
        return ApiResponse.ok(adminService.listRolesPage(roleCode, roleName, status, page, size, sortBy, sortDir));
    }

    @PostMapping("/roles")
    @PreAuthorize("hasAuthority('sys:role:edit')")
    public ApiResponse<SysRole> createRole(@Valid @RequestBody RoleAdminRequest request) {
        return ApiResponse.ok(adminService.createRole(request));
    }

    @PutMapping("/roles/{id}")
    @PreAuthorize("hasAuthority('sys:role:edit')")
    public ApiResponse<SysRole> updateRole(@PathVariable Long id,
                                           @Valid @RequestBody RoleAdminRequest request) {
        return ApiResponse.ok(adminService.updateRole(id, request));
    }

    @DeleteMapping("/roles/{id}")
    @PreAuthorize("hasAuthority('sys:role:edit')")
    public ApiResponse<String> deleteRole(@PathVariable Long id) {
        adminService.deleteRole(id);
        return ApiResponse.ok("删除成功");
    }

    @GetMapping("/systems/page")
    @PreAuthorize("hasAuthority('sys:system:view')")
    public ApiResponse<AdminPageResult<SystemAdminItem>> listSystemsPage(
            @RequestParam(name = "systemCode", required = false) String systemCode,
            @RequestParam(name = "systemName", required = false) String systemName,
            @RequestParam(name = "status", required = false) Integer status,
            @RequestParam(name = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(name = "size", required = false, defaultValue = "10") Integer size,
            @RequestParam(name = "sortBy", required = false, defaultValue = "id") String sortBy,
            @RequestParam(name = "sortDir", required = false, defaultValue = "asc") String sortDir) {
        return ApiResponse.ok(adminService.listSystemsPage(systemCode, systemName, status, page, size, sortBy, sortDir));
    }

    @PostMapping("/systems")
    @PreAuthorize("hasAuthority('sys:system:edit')")
    public ApiResponse<SysSystem> createSystem(@Valid @RequestBody SystemAdminRequest request) {
        return ApiResponse.ok(adminService.createSystem(request));
    }

    @PutMapping("/systems/{id}")
    @PreAuthorize("hasAuthority('sys:system:edit')")
    public ApiResponse<SysSystem> updateSystem(@PathVariable Long id,
                                               @Valid @RequestBody SystemAdminRequest request) {
        return ApiResponse.ok(adminService.updateSystem(id, request));
    }

    @DeleteMapping("/systems/{id}")
    @PreAuthorize("hasAuthority('sys:system:edit')")
    public ApiResponse<String> deleteSystem(@PathVariable Long id) {
        adminService.deleteSystem(id);
        return ApiResponse.ok("删除成功");
    }

    @GetMapping("/menus/page")
    @PreAuthorize("hasAuthority('sys:menu:view')")
    public ApiResponse<AdminPageResult<MenuAdminItem>> listMenusPage(
            @RequestParam(name = "systemId", required = false) Long systemId,
            @RequestParam(name = "menuName", required = false) String menuName,
            @RequestParam(name = "visible", required = false) Integer visible,
            @RequestParam(name = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(name = "size", required = false, defaultValue = "10") Integer size,
            @RequestParam(name = "sortBy", required = false, defaultValue = "id") String sortBy,
            @RequestParam(name = "sortDir", required = false, defaultValue = "asc") String sortDir) {
        return ApiResponse.ok(adminService.listMenusPage(systemId, menuName, visible, page, size, sortBy, sortDir));
    }

    @PostMapping("/menus")
    @PreAuthorize("hasAuthority('sys:menu:edit')")
    public ApiResponse<SysMenu> createMenu(@Valid @RequestBody MenuAdminRequest request) {
        return ApiResponse.ok(adminService.createMenu(request));
    }

    @PutMapping("/menus/{id}")
    @PreAuthorize("hasAuthority('sys:menu:edit')")
    public ApiResponse<SysMenu> updateMenu(@PathVariable Long id,
                                           @Valid @RequestBody MenuAdminRequest request) {
        return ApiResponse.ok(adminService.updateMenu(id, request));
    }

    @DeleteMapping("/menus/{id}")
    @PreAuthorize("hasAuthority('sys:menu:edit')")
    public ApiResponse<String> deleteMenu(@PathVariable Long id) {
        adminService.deleteMenu(id);
        return ApiResponse.ok("删除成功");
    }

    @GetMapping("/projects/page")
    @PreAuthorize("hasAuthority('sys:project:view')")
    public ApiResponse<AdminPageResult<ProjectAdminItem>> listProjectsPage(
            @RequestParam(name = "systemId", required = false) Long systemId,
            @RequestParam(name = "projectCode", required = false) String projectCode,
            @RequestParam(name = "projectName", required = false) String projectName,
            @RequestParam(name = "status", required = false) Integer status,
            @RequestParam(name = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(name = "size", required = false, defaultValue = "10") Integer size,
            @RequestParam(name = "sortBy", required = false, defaultValue = "id") String sortBy,
            @RequestParam(name = "sortDir", required = false, defaultValue = "asc") String sortDir) {
        return ApiResponse.ok(adminService.listProjectsPage(systemId, projectCode, projectName, status, page, size, sortBy, sortDir));
    }

    @PostMapping("/projects")
    @PreAuthorize("hasAuthority('sys:project:edit')")
    public ApiResponse<com.example.keti.entity.SysProject> createProject(@Valid @RequestBody ProjectAdminRequest request) {
        return ApiResponse.ok(adminService.createProject(request));
    }

    @PutMapping("/projects/{id}")
    @PreAuthorize("hasAuthority('sys:project:edit')")
    public ApiResponse<com.example.keti.entity.SysProject> updateProject(@PathVariable Long id,
                                                                          @Valid @RequestBody ProjectAdminRequest request) {
        return ApiResponse.ok(adminService.updateProject(id, request));
    }

    @DeleteMapping("/projects/{id}")
    @PreAuthorize("hasAuthority('sys:project:edit')")
    public ApiResponse<String> deleteProject(@PathVariable Long id) {
        adminService.deleteProject(id);
        return ApiResponse.ok("删除成功");
    }

    @GetMapping("/roles/{id}/menus")
    @PreAuthorize("hasAuthority('sys:role:view')")
    public ApiResponse<List<Long>> getRoleMenusBySystem(@PathVariable Long id,
                                                         @RequestParam Long systemId) {
        return ApiResponse.ok(adminService.getRoleMenuIdsBySystem(id, systemId));
    }

    @PostMapping("/user-system-roles")
    @PreAuthorize("hasAuthority('sys:role:edit')")
    public ApiResponse<String> assignUserSystemRoles(@Valid @RequestBody UserSystemRoleAssignRequest request) {
        adminService.assignUserSystemRoles(request);
        return ApiResponse.ok("分配成功");
    }
}
