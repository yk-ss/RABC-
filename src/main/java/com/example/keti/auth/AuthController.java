package com.example.keti.auth;

import com.example.keti.auth.dto.*;
import com.example.keti.common.ApiResponse;
import com.example.keti.common.BizException;
import com.example.keti.entity.SysUser;
import com.example.keti.security.*;
import com.example.keti.service.UserService;
import com.example.keti.admin.AdminService;
import com.example.keti.entity.SysUserProfile;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final JwtTokenProvider jwtTokenProvider;
    private final SsoProperties ssoProperties;
    private final SsoCodeService ssoCodeService;
    private final AiRiskEngine aiRiskEngine;
    private final RiskDecisionEngine riskDecisionEngine;
    private final TokenSessionService tokenSessionService;
    private final SecondaryAuthService secondaryAuthService;
    private final LogoutNotifyService logoutNotifyService;
    private final AdminService adminService;

    public AuthController(UserService userService,
                          JwtTokenProvider jwtTokenProvider,
                          SsoProperties ssoProperties,
                          SsoCodeService ssoCodeService,
                          AiRiskEngine aiRiskEngine,
                          RiskDecisionEngine riskDecisionEngine,
                          TokenSessionService tokenSessionService,
                          SecondaryAuthService secondaryAuthService,
                          LogoutNotifyService logoutNotifyService,
                          AdminService adminService) {
        this.userService = userService;
        this.jwtTokenProvider = jwtTokenProvider;
        this.ssoProperties = ssoProperties;
        this.ssoCodeService = ssoCodeService;
        this.aiRiskEngine = aiRiskEngine;
        this.riskDecisionEngine = riskDecisionEngine;
        this.tokenSessionService = tokenSessionService;
        this.secondaryAuthService = secondaryAuthService;
        this.logoutNotifyService = logoutNotifyService;
        this.adminService = adminService;
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request,
                                            HttpServletRequest httpRequest) {
        SysUser user = userService.validateAndGet(request.getUsername(), request.getPassword());
        int score = aiRiskEngine.scoreLogin(user.getId(), user.getRoles(), httpRequest);
        RiskDecision decision = riskDecisionEngine.decide(score);

        if (decision.action() == RiskAction.BLOCK) {
            throw new BizException(4013, "登录风险过高，已拦截");
        }
        if (decision.action() == RiskAction.CHALLENGE) {
            String challengeId = secondaryAuthService.issueLoginChallenge(user.getId(), Duration.ofMinutes(5));
            return ApiResponse.ok(LoginResponse.challenge(challengeId));
        }

        return ApiResponse.ok(LoginResponse.success(issueTokenForUser(user, decision)));
    }

    @PostMapping("/challenge/verify")
    public ApiResponse<LoginResponse> verifyChallenge(@Valid @RequestBody ChallengeVerifyRequest request) {
        Long userId = secondaryAuthService.verifyLoginChallenge(request.getChallengeId(), request.getOtpCode());
        if (userId == null) {
            throw new BizException(4015, "二次验证失败或已过期");
        }
        SysUser user = userService.getById(userId);
        if (user == null) {
            throw new BizException(4007, "用户不存在或已禁用");
        }
        String challengePass = secondaryAuthService.issueAccessPass(userId, Duration.ofMinutes(3));
        RiskDecision decision = new RiskDecision(40, RiskAction.ALLOW, "二次验证通过");
        return ApiResponse.ok(LoginResponse.successWithPass(issueTokenForUser(user, decision), challengePass));
    }

    @PostMapping("/sso/login")
    public ApiResponse<String> ssoLogin(@Valid @RequestBody LoginRequest request,
                                        @RequestParam String clientId,
                                        @RequestParam String redirectUri,
                                        @RequestParam(required = false) String state) {
        if (!ssoProperties.isAllowedRedirect(clientId, redirectUri)) {
            throw new BizException(4004, "非法的 clientId 或 redirectUri");
        }
        SysUser user = userService.validateAndGet(request.getUsername(), request.getPassword());
        String code = ssoCodeService.issueCode(user.getId(), clientId, redirectUri, ssoProperties.getCodeTtlSeconds());

        String redirect = redirectUri + "?code=" + code + (state != null && !state.isBlank() ? "&state=" + state : "");
        return ApiResponse.ok(redirect);
    }

    @PostMapping("/sso/token")
    public ApiResponse<LoginResponse> exchangeSsoCode(@RequestParam String clientId,
                                                       @RequestParam String redirectUri,
                                                       @RequestParam String code,
                                                       HttpServletRequest httpRequest) {
        if (!ssoProperties.isAllowedRedirect(clientId, redirectUri)) {
            throw new BizException(4004, "非法的 clientId 或 redirectUri");
        }
        SsoCodeService.SsoCodePayload payload = ssoCodeService.consumeCode(code);
        if (payload == null) {
            throw new BizException(4005, "code 无效或已过期");
        }
        if (!clientId.equals(payload.clientId()) || !redirectUri.equals(payload.redirectUri())) {
            throw new BizException(4006, "code 与 client/redirect 不匹配");
        }

        SysUser user = userService.getById(payload.userId());
        if (user == null) {
            throw new BizException(4007, "用户不存在或已禁用");
        }

        int score = aiRiskEngine.scoreLogin(user.getId(), user.getRoles(), httpRequest);
        RiskDecision decision = riskDecisionEngine.decide(score);
        if (decision.action() == RiskAction.BLOCK) {
            throw new BizException(4013, "登录风险过高，已拦截");
        }
        if (decision.action() == RiskAction.CHALLENGE) {
            String challengeId = secondaryAuthService.issueLoginChallenge(user.getId(), Duration.ofMinutes(5));
            return ApiResponse.ok(LoginResponse.challenge(challengeId));
        }

        return ApiResponse.ok(LoginResponse.success(issueTokenForUser(user, decision)));
    }

    @GetMapping("/me")
    public ApiResponse<UserInfoResponse> me() {
        SysUser user = CurrentUser.get();
        if (user == null) {
            throw new BizException(4010, "未登录");
        }
        Long systemId = 1L;
        SysUserProfile profile = adminService.getOrCreateUserProfile(user.getId(), systemId);
        return ApiResponse.ok(new UserInfoResponse(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getRoles(),
                user.getPermissions(),
                parseAvatar(profile.getExtJson()),
                profile.getEmail(),
                profile.getPhone(),
                parseGender(profile.getExtJson())
        ));
    }

    @GetMapping("/menus")
    public ApiResponse<List<RouteMenu>> menus() {
        Long userId = CurrentUser.getId();
        if (userId == null) {
            throw new BizException(4010, "未登录");
        }
        List<String> paths = userService.getMenusByUserId(userId);
        List<RouteMenu> menus = new ArrayList<>();
        for (String path : paths) {
            if ("/dashboard".equals(path)) {
                menus.add(new RouteMenu(path, "Dashboard", "DashboardView", "dashboard:view"));
            } else if ("/system/users".equals(path)) {
                menus.add(new RouteMenu(path, "UserManage", "UserManageView", "sys:user:view"));
            } else if ("/system/roles".equals(path)) {
                menus.add(new RouteMenu(path, "RoleManage", "RoleManageView", "sys:role:view"));
            } else if ("/system/super-admin".equals(path)) {
                menus.add(new RouteMenu(path, "SuperAdmin", "SuperAdminView", "sys:admin:view"));
            } else if ("/system/menus".equals(path)) {
                menus.add(new RouteMenu(path, "MenuManage", "MenuManageView", "sys:menu:view"));
            } else if ("/system/systems".equals(path)) {
                menus.add(new RouteMenu(path, "SystemManage", "SystemManageView", "sys:system:view"));
            } else if ("/system/projects".equals(path)) {
                menus.add(new RouteMenu(path, "ProjectManage", "ProjectManageView", "sys:project:view"));
            }
        }
        return ApiResponse.ok(menus);
    }

    @PostMapping("/logout")
    public ApiResponse<String> logout(HttpServletRequest request) {
        Long userId = CurrentUser.getId();
        if (userId == null) {
            throw new BizException(4010, "未登录");
        }

        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith("Bearer ")) {
            throw new BizException(4011, "Token 缺失");
        }
        String token = header.substring(7);
        String tokenId = jwtTokenProvider.getTokenId(token);
        Duration ttl = jwtTokenProvider.getRemainingTtl(token);
        tokenSessionService.revokeToken(tokenId, ttl);
        tokenSessionService.revokeAllByUser(userId, ttl);
        logoutNotifyService.notifyAllClients(userId);
        return ApiResponse.ok("已全局登出");
    }

    @PutMapping("/profile")
    public ApiResponse<String> updateProfile(@Valid @RequestBody ProfileUpdateRequest request) {
        Long userId = CurrentUser.getId();
        if (userId == null) {
            throw new BizException(4010, "未登录");
        }
        adminService.updateUserProfile(userId, 1L, request.getNickname(), request.getPhone(), request.getEmail(), request.getGender(), request.getAvatar());
        return ApiResponse.ok("资料保存成功");
    }

    @PutMapping("/password")
    public ApiResponse<String> changePassword(@Valid @RequestBody PasswordChangeRequest request) {
        Long userId = CurrentUser.getId();
        if (userId == null) {
            throw new BizException(4010, "未登录");
        }
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BizException(4001, "两次输入的新密码不一致");
        }
        adminService.changePassword(userId, request.getOldPassword(), request.getNewPassword());
        return ApiResponse.ok("密码修改成功");
    }

    @PostMapping("/verify-password")
    public ApiResponse<String> verifyPassword(@Valid @RequestBody VerifyPasswordRequest request) {
        Long userId = CurrentUser.getId();
        if (userId == null) {
            throw new BizException(4010, "未登录");
        }
        userService.verifyPassword(userId, request.getPassword());
        return ApiResponse.ok("验证通过");
    }

    @GetMapping("/perm-demo")
    @PreAuthorize("hasAuthority('sys:user:edit')")
    public ApiResponse<String> permDemo() {
        return ApiResponse.ok("你拥有 sys:user:edit 权限");
    }

    private String issueTokenForUser(SysUser user, RiskDecision decision) {
        String token = jwtTokenProvider.createToken(user.getId(), user.getUsername(), decision);
        String tokenId = jwtTokenProvider.getTokenId(token);
        Duration ttl = jwtTokenProvider.getRemainingTtl(token);
        tokenSessionService.saveUserSession(user.getId(), tokenId, ttl);
        return token;
    }

    private String parseGender(String extJson) {
        if (extJson == null || extJson.isBlank()) {
            return "female";
        }
        return extJson.contains("male") ? "male" : "female";
    }

    private String parseAvatar(String extJson) {
        if (extJson == null || extJson.isBlank()) {
            return "";
        }
        String key = "\"avatar\":\"";
        int start = extJson.indexOf(key);
        if (start < 0) {
            return "";
        }
        int valueStart = start + key.length();
        int valueEnd = extJson.indexOf('"', valueStart);
        if (valueEnd < 0) {
            return "";
        }
        return extJson.substring(valueStart, valueEnd);
    }
}
