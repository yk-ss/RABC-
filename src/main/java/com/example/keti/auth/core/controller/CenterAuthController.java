package com.example.keti.auth.core.controller;

import com.example.keti.auth.core.dto.CenterUserInfoResponse;
import com.example.keti.auth.core.dto.TokenPairResponse;
import com.example.keti.auth.core.service.AuthCoreService;
import com.example.keti.common.ApiResponse;
import com.example.keti.entity.SysUser;
import com.example.keti.service.UserService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/center-auth")
public class CenterAuthController {

    private final AuthCoreService authCoreService;
    private final UserService userService;

    public CenterAuthController(AuthCoreService authCoreService, UserService userService) {
        this.authCoreService = authCoreService;
        this.userService = userService;
    }

    @PostMapping("/authorize")
    public ApiResponse<String> authorize(@RequestParam String clientId,
                                         @RequestParam String clientSecret,
                                         @RequestParam String username,
                                         @RequestParam String password,
                                         @RequestParam String redirectUri,
                                         @RequestParam(required = false) String state) {
        String code = authCoreService.issueAuthorizationCode(clientId, clientSecret, username, password, redirectUri);
        String redirect = redirectUri + "?code=" + code + (state == null || state.isBlank() ? "" : "&state=" + state);
        return ApiResponse.ok(redirect);
    }

    @PostMapping("/token")
    public ApiResponse<TokenPairResponse> token(@RequestParam String clientId,
                                                @RequestParam String clientSecret,
                                                @RequestParam String code,
                                                @RequestParam String redirectUri) {
        return ApiResponse.ok(authCoreService.exchangeCode(clientId, clientSecret, code, redirectUri));
    }

    @PostMapping("/refresh")
    public ApiResponse<TokenPairResponse> refresh(@RequestParam String clientId,
                                                  @RequestParam String clientSecret,
                                                  @RequestParam String refreshToken) {
        return ApiResponse.ok(authCoreService.refresh(clientId, clientSecret, refreshToken));
    }

    @PostMapping("/logout")
    public ApiResponse<String> logout(@RequestParam String accessToken) {
        authCoreService.logout(accessToken);
        return ApiResponse.ok("ok");
    }

    @GetMapping("/me")
    public ApiResponse<CenterUserInfoResponse> me(@RequestParam String accessToken) {
        Long userId = authCoreService.getUserIdByAccessToken(accessToken);
        SysUser user = userService.getById(userId);
        CenterUserInfoResponse response = new CenterUserInfoResponse(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getStatus(),
                user.getRoles(),
                user.getPermissions()
        );
        return ApiResponse.ok(response);
    }
}
