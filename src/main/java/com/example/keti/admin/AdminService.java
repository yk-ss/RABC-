package com.example.keti.admin;

import com.example.keti.admin.dto.*;
import com.example.keti.common.BizException;
import com.example.keti.entity.SysMenu;
import com.example.keti.entity.SysProject;
import com.example.keti.entity.SysRole;
import com.example.keti.entity.SysSystem;
import com.example.keti.entity.SysUser;
import com.example.keti.repository.*;
import com.example.keti.entity.SysUserProfile;
import jakarta.transaction.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class AdminService {

    private final SysUserRepository sysUserRepository;
    private final SysRoleRepository sysRoleRepository;
    private final SysSystemRepository sysSystemRepository;
    private final SysMenuRepository sysMenuRepository;
    private final SysProjectRepository sysProjectRepository;
    private final SysUserProfileRepository sysUserProfileRepository;
    private final AdminQueryRepository adminQueryRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminService(SysUserRepository sysUserRepository,
                        SysRoleRepository sysRoleRepository,
                        SysSystemRepository sysSystemRepository,
                        SysMenuRepository sysMenuRepository,
                        SysProjectRepository sysProjectRepository,
                        SysUserProfileRepository sysUserProfileRepository,
                        AdminQueryRepository adminQueryRepository,
                        PasswordEncoder passwordEncoder) {
        this.sysUserRepository = sysUserRepository;
        this.sysRoleRepository = sysRoleRepository;
        this.sysSystemRepository = sysSystemRepository;
        this.sysMenuRepository = sysMenuRepository;
        this.sysProjectRepository = sysProjectRepository;
        this.sysUserProfileRepository = sysUserProfileRepository;
        this.adminQueryRepository = adminQueryRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<UserAdminItem> listUsers() {
        return adminQueryRepository.findUserItems();
    }

    public AdminPageResult<UserAdminItem> listUsersPage(String username,
                                                        String nickname,
                                                        Integer status,
                                                        Integer page,
                                                        Integer size,
                                                        String sortBy,
                                                        String sortDir) {
        int p = page == null ? 1 : page;
        int s = size == null ? 10 : size;
        return adminQueryRepository.findUserItemsPage(username, nickname, status, p, s, sortBy, sortDir);
    }

    public List<SysRole> listRoles() {
        return sysRoleRepository.findAll();
    }

    public AdminPageResult<SysRole> listRolesPage(String roleCode,
                                                  String roleName,
                                                  Integer status,
                                                  Integer page,
                                                  Integer size,
                                                  String sortBy,
                                                  String sortDir) {
        int p = page == null ? 1 : page;
        int s = size == null ? 10 : size;
        AdminPageResult<Object[]> raw = adminQueryRepository.findRoleItemsPage(roleCode, roleName, status, p, s, sortBy, sortDir);
        List<SysRole> items = new ArrayList<>();
        for (Object[] row : raw.getItems()) {
            SysRole role = new SysRole();
            role.setId(((Number) row[0]).longValue());
            role.setRoleCode(row[1] == null ? null : row[1].toString());
            role.setRoleName(row[2] == null ? null : row[2].toString());
            role.setStatus(row[3] == null ? null : ((Number) row[3]).intValue());
            items.add(role);
        }
        return new AdminPageResult<>(items, raw.getTotal(), raw.getPage(), raw.getSize());
    }

    public AdminPageResult<SystemAdminItem> listSystemsPage(String systemCode,
                                                            String systemName,
                                                            Integer status,
                                                            Integer page,
                                                            Integer size,
                                                            String sortBy,
                                                            String sortDir) {
        int p = page == null ? 1 : page;
        int s = size == null ? 10 : size;
        return adminQueryRepository.findSystemItemsPage(systemCode, systemName, status, p, s, sortBy, sortDir);
    }

    public AdminPageResult<MenuAdminItem> listMenusPage(Long systemId,
                                                        String menuName,
                                                        Integer visible,
                                                        Integer page,
                                                        Integer size,
                                                        String sortBy,
                                                        String sortDir) {
        int p = page == null ? 1 : page;
        int s = size == null ? 10 : size;
        return adminQueryRepository.findMenuItemsPage(systemId, menuName, visible, p, s, sortBy, sortDir);
    }

    @Transactional
    public SysUser createUser(UserAdminRequest request) {
        if (sysUserRepository.findByUsername(request.getUsername()).isPresent()) {
            throw new BizException(4101, "用户名已存在");
        }
        if (request.getPassword() == null || request.getPassword().isBlank()) {
            throw new BizException(4102, "新增用户必须设置密码");
        }

        SysUser user = new SysUser();
        user.setUsername(request.getUsername().trim());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setNickname(request.getNickname().trim());
        user.setStatus(request.getStatus());
        SysUser saved = sysUserRepository.save(user);

        // 支持多角色
        List<Long> roleIds = request.getRoleIds();
        if (roleIds != null && !roleIds.isEmpty()) {
            for (Long roleId : roleIds) {
                validateRoleId(roleId);
            }
            adminQueryRepository.replaceUserRoles(Objects.requireNonNull(saved.getId(), "Saved user id must not be null"), roleIds);
        }
        return saved;
    }

    @Transactional
    public SysUser updateUser(Long id, UserAdminRequest request) {
        SysUser user = sysUserRepository.findById(id)
                .orElseThrow(() -> new BizException(4103, "用户不存在"));

        if (!user.getUsername().equals(request.getUsername())) {
            sysUserRepository.findByUsername(request.getUsername()).ifPresent(existed -> {
                throw new BizException(4101, "用户名已存在");
            });
        }

        user.setUsername(request.getUsername().trim());
        user.setNickname(request.getNickname().trim());
        user.setStatus(request.getStatus());
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }
        SysUser saved = sysUserRepository.save(user);

        // 支持多角色
        List<Long> roleIds = request.getRoleIds();
        if (roleIds != null && !roleIds.isEmpty()) {
            for (Long roleId : roleIds) {
                validateRoleId(roleId);
            }
            adminQueryRepository.replaceUserRoles(id, roleIds);
        }
        return saved;
    }

    @Transactional
    public void deleteUser(Long id) {
        if (!sysUserRepository.existsById(id)) {
            throw new BizException(4103, "用户不存在");
        }
        adminQueryRepository.deleteUserRoles(id);
        sysUserRepository.deleteById(id);
    }

    @Transactional
    public SysRole createRole(RoleAdminRequest request) {
        if (sysRoleRepository.findByRoleCode(request.getRoleCode()).isPresent()) {
            throw new BizException(4201, "角色编码已存在");
        }

        Long systemId = request.getSystemId();
        if (systemId == null) {
            throw new BizException(4204, "请选择分配系统");
        }
        validateSystemExists(systemId);

        List<Long> menuIds = request.getMenuIds();
        validateMenuIds(systemId, menuIds);

        SysRole role = new SysRole();
        role.setRoleCode(request.getRoleCode().trim());
        role.setRoleName(request.getRoleName().trim());
        role.setStatus(request.getStatus());
        SysRole saved = sysRoleRepository.save(role);
        Long savedRoleId = Objects.requireNonNull(saved.getId(), "Saved role id must not be null");

        if (menuIds != null && !menuIds.isEmpty()) {
            replaceRoleMenus(savedRoleId, menuIds);
        }
        return saved;
    }

    @Transactional
    public SysRole updateRole(Long id, RoleAdminRequest request) {
        SysRole role = sysRoleRepository.findById(id)
                .orElseThrow(() -> new BizException(4202, "角色不存在"));

        if (!role.getRoleCode().equals(request.getRoleCode())) {
            sysRoleRepository.findByRoleCode(request.getRoleCode()).ifPresent(existed -> {
                throw new BizException(4201, "角色编码已存在");
            });
        }

        Long systemId = request.getSystemId();
        if (systemId == null) {
            throw new BizException(4204, "请选择分配系统");
        }
        validateSystemExists(systemId);

        List<Long> menuIds = request.getMenuIds();
        validateMenuIds(systemId, menuIds);

        role.setRoleCode(request.getRoleCode().trim());
        role.setRoleName(request.getRoleName().trim());
        role.setStatus(request.getStatus());
        SysRole saved = sysRoleRepository.save(role);
        Long savedRoleId = Objects.requireNonNull(saved.getId(), "Saved role id must not be null");

        replaceRoleMenus(savedRoleId, menuIds == null ? List.of() : menuIds);
        return saved;
    }

    @Transactional
    public void deleteRole(Long id) {
        if (!sysRoleRepository.existsById(id)) {
            throw new BizException(4202, "角色不存在");
        }

        long userCount = adminQueryRepository.countUsersByRoleId(id);
        long userSystemRoleCount = adminQueryRepository.countUserSystemRolesByRoleId(id);
        if (userCount > 0 || userSystemRoleCount > 0) {
            throw new BizException(4203, "该角色已分配给用户，不能删除");
        }

        sysRoleRepository.deleteById(id);
    }

    @Transactional
    public SysSystem createSystem(SystemAdminRequest request) {
        if (sysSystemRepository.findBySystemCode(request.getSystemCode().trim()).isPresent()) {
            throw new BizException(4301, "系统编码已存在");
        }
        SysSystem system = new SysSystem();
        system.setSystemCode(request.getSystemCode().trim());
        system.setSystemName(request.getSystemName().trim());
        system.setStatus(request.getStatus());
        return sysSystemRepository.save(system);
    }

    @Transactional
    public SysSystem updateSystem(Long id, SystemAdminRequest request) {
        SysSystem system = sysSystemRepository.findById(id)
                .orElseThrow(() -> new BizException(4302, "系统不存在"));
        if (!system.getSystemCode().equals(request.getSystemCode().trim())) {
            sysSystemRepository.findBySystemCode(request.getSystemCode().trim()).ifPresent(existed -> {
                throw new BizException(4301, "系统编码已存在");
            });
        }
        system.setSystemCode(request.getSystemCode().trim());
        system.setSystemName(request.getSystemName().trim());
        system.setStatus(request.getStatus());
        return sysSystemRepository.save(system);
    }

    @Transactional
    public void deleteSystem(Long id) {
        SysSystem system = sysSystemRepository.findById(id)
                .orElseThrow(() -> new BizException(4302, "系统不存在"));
        Long systemId = Objects.requireNonNull(system.getId(), "System id must not be null");

        if (adminQueryRepository.findMenuItemsPage(systemId, null, null, 1, 1, "id", "asc").getTotal() > 0) {
            throw new BizException(4303, "系统下存在菜单，不能删除");
        }
        if (adminQueryRepository.countProjectsBySystemId(systemId) > 0) {
            throw new BizException(4304, "系统下存在项目，不能删除");
        }
        if (adminQueryRepository.countUserSystemRolesBySystemId(systemId) > 0
                || adminQueryRepository.countUserProfilesBySystemId(systemId) > 0) {
            throw new BizException(4305, "系统下存在用户关联数据，不能删除");
        }
        sysSystemRepository.deleteById(systemId);
    }

    @Transactional
    public SysMenu createMenu(MenuAdminRequest request) {
        validateSystemExists(request.getSystemId());
        if (adminQueryRepository.existsMenuPathExcludeId(request.getPath().trim(), null)) {
            throw new BizException(4401, "菜单路径已存在");
        }
        SysMenu menu = new SysMenu();
        menu.setSystemId(request.getSystemId());
        menu.setParentId(request.getParentId());
        menu.setPath(request.getPath().trim());
        menu.setName(request.getName().trim());
        menu.setComponent(request.getComponent().trim());
        menu.setSortNo(request.getSortNo());
        menu.setVisible(request.getVisible());
        return sysMenuRepository.save(menu);
    }

    @Transactional
    public SysMenu updateMenu(Long id, MenuAdminRequest request) {
        SysMenu menu = sysMenuRepository.findById(id)
                .orElseThrow(() -> new BizException(4402, "菜单不存在"));
        validateSystemExists(request.getSystemId());
        if (adminQueryRepository.existsMenuPathExcludeId(request.getPath().trim(), id)) {
            throw new BizException(4401, "菜单路径已存在");
        }
        menu.setSystemId(request.getSystemId());
        menu.setParentId(request.getParentId());
        menu.setPath(request.getPath().trim());
        menu.setName(request.getName().trim());
        menu.setComponent(request.getComponent().trim());
        menu.setSortNo(request.getSortNo());
        menu.setVisible(request.getVisible());
        return sysMenuRepository.save(menu);
    }

    @Transactional
    public void deleteMenu(Long id) {
        if (!sysMenuRepository.existsById(id)) {
            throw new BizException(4402, "菜单不存在");
        }
        if (adminQueryRepository.countChildrenMenus(id) > 0) {
            throw new BizException(4403, "请先删除子菜单");
        }
        if (adminQueryRepository.countMenuPermissions(id) > 0) {
            throw new BizException(4404, "菜单已绑定权限，不能删除");
        }
        sysMenuRepository.deleteById(id);
    }

    public AdminPageResult<ProjectAdminItem> listProjectsPage(Long systemId,
                                                              String projectCode,
                                                              String projectName,
                                                              Integer status,
                                                              Integer page,
                                                              Integer size,
                                                              String sortBy,
                                                              String sortDir) {
        int p = page == null ? 1 : page;
        int s = size == null ? 10 : size;
        return adminQueryRepository.findProjectItemsPage(systemId, projectCode, projectName, status, p, s, sortBy, sortDir);
    }

    @Transactional
    public SysProject createProject(ProjectAdminRequest request) {
        validateSystemExists(request.getSystemId());
        if (adminQueryRepository.existsProjectCodeExcludeId(request.getProjectCode().trim(), null)) {
            throw new BizException(4501, "项目编码已存在");
        }
        SysProject project = new SysProject();
        project.setSystemId(request.getSystemId());
        project.setProjectCode(request.getProjectCode().trim());
        project.setProjectName(request.getProjectName().trim());
        project.setOwnerUserId(request.getOwnerUserId());
        project.setStatus(request.getStatus());
        return sysProjectRepository.save(project);
    }

    @Transactional
    public SysProject updateProject(Long id, ProjectAdminRequest request) {
        SysProject project = sysProjectRepository.findById(id)
                .orElseThrow(() -> new BizException(4502, "项目不存在"));
        validateSystemExists(request.getSystemId());
        if (adminQueryRepository.existsProjectCodeExcludeId(request.getProjectCode().trim(), id)) {
            throw new BizException(4501, "项目编码已存在");
        }
        project.setSystemId(request.getSystemId());
        project.setProjectCode(request.getProjectCode().trim());
        project.setProjectName(request.getProjectName().trim());
        project.setOwnerUserId(request.getOwnerUserId());
        project.setStatus(request.getStatus());
        return sysProjectRepository.save(project);
    }

    @Transactional
    public void deleteProject(Long id) {
        if (!sysProjectRepository.existsById(id)) {
            throw new BizException(4502, "项目不存在");
        }
        sysProjectRepository.deleteById(id);
    }

    @Transactional
    public void assignUserSystemRoles(UserSystemRoleAssignRequest request) {
        if (!sysUserRepository.existsById(request.getUserId())) {
            throw new BizException(4103, "用户不存在");
        }
        validateSystemExists(request.getSystemId());
        for (Long roleId : request.getRoleIds()) {
            validateRoleId(roleId);
        }
        adminQueryRepository.replaceUserSystemRoles(request.getUserId(), request.getSystemId(), request.getRoleIds());
    }

    public List<Long> getRoleMenuIdsBySystem(Long roleId, Long systemId) {
        validateRoleId(roleId);
        validateSystemExists(systemId);
        return adminQueryRepository.findMenuIdsByRoleIdAndSystemId(roleId, systemId);
    }

    private Long validateRoleId(Long roleId) {
        if (roleId == null) {
            return null;
        }
        if (!sysRoleRepository.existsById(roleId)) {
            throw new BizException(4202, "角色不存在");
        }
        return roleId;
    }

    private void validateSystemExists(Long systemId) {
        if (systemId == null || !sysSystemRepository.existsById(systemId)) {
            throw new BizException(4302, "系统不存在");
        }
    }

    private void validateMenuIds(Long systemId, List<Long> menuIds) {
        if (menuIds == null || menuIds.isEmpty()) {
            return;
        }
        for (Long menuId : menuIds) {
            if (menuId == null) {
                throw new BizException(4402, "菜单不存在");
            }
            SysMenu menu = sysMenuRepository.findById(menuId)
                    .orElseThrow(() -> new BizException(4402, "菜单不存在"));
            if (!systemId.equals(menu.getSystemId())) {
                throw new BizException(4205, "所选菜单与系统不匹配");
            }
        }
    }

    private void replaceRoleMenus(Long roleId, List<Long> menuIds) {
        adminQueryRepository.deleteRolePermissions(roleId);
        if (menuIds == null || menuIds.isEmpty()) {
            return;
        }
        for (Long menuId : menuIds) {
            adminQueryRepository.insertRolePermission(roleId, menuId);
        }
    }

    @Transactional
    public SysUserProfile getOrCreateUserProfile(Long userId, Long systemId) {
        return sysUserProfileRepository.findByUserIdAndSystemId(userId, systemId)
                .orElseGet(() -> {
                    SysUserProfile p = new SysUserProfile();
                    p.setUserId(userId);
                    p.setSystemId(systemId);
                    SysUser u = sysUserRepository.findById(userId).orElse(null);
                    p.setDisplayName(u == null ? "" : u.getNickname());
                    p.setEmail("ry@163.com");
                    p.setPhone("15888888888");
                    p.setExtJson("{\"gender\":\"female\"}");
                    p.setStatus(1);
                    return sysUserProfileRepository.save(p);
                });
    }

    @Transactional
    public void updateUserProfile(Long userId, Long systemId, String nickname, String phone, String email, String gender, String avatar) {
        SysUser user = sysUserRepository.findById(userId).orElseThrow(() -> new BizException(4103, "用户不存在"));
        user.setNickname(nickname == null ? user.getNickname() : nickname.trim());
        sysUserRepository.save(user);

        SysUserProfile p = getOrCreateUserProfile(userId, systemId);
        p.setDisplayName(nickname == null ? p.getDisplayName() : nickname.trim());
        p.setPhone(phone == null ? p.getPhone() : phone.trim());
        p.setEmail(email == null ? p.getEmail() : email.trim());
        String g = (gender == null || gender.isBlank()) ? "female" : gender;
        String avatarValue = (avatar == null || avatar.isBlank()) ? "" : avatar.trim();
        p.setExtJson("{\"gender\":\"" + g + "\",\"avatar\":\"" + avatarValue + "\"}");
        sysUserProfileRepository.save(p);
    }

    @Transactional
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        SysUser user = sysUserRepository.findById(userId).orElseThrow(() -> new BizException(4103, "用户不存在"));
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new BizException(4002, "当前密码错误");
        }
        if (newPassword == null || newPassword.isBlank()) {
            throw new BizException(4601, "新密码不能为空");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        sysUserRepository.save(user);
    }
}
