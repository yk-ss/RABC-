package com.example.keti.auth.core.service;

import com.example.keti.auth.core.dto.TokenPairResponse;
import com.example.keti.auth.core.entity.AuthAuthorizationCode;
import com.example.keti.auth.core.entity.AuthClient;
import com.example.keti.auth.core.entity.AuthToken;
import com.example.keti.auth.core.repository.AuthAuthorizationCodeRepository;
import com.example.keti.auth.core.repository.AuthClientRepository;
import com.example.keti.auth.core.repository.AuthTokenRepository;
import com.example.keti.common.BizException;
import com.example.keti.entity.SysUser;
import com.example.keti.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;

@Service
public class AuthCoreService {

    private final SecureRandom secureRandom = new SecureRandom();
    private final AuthClientRepository authClientRepository;
    private final AuthAuthorizationCodeRepository authorizationCodeRepository;
    private final AuthTokenRepository authTokenRepository;
    private final UserService userService;

    public AuthCoreService(AuthClientRepository authClientRepository,
                           AuthAuthorizationCodeRepository authorizationCodeRepository,
                           AuthTokenRepository authTokenRepository,
                           UserService userService) {
        this.authClientRepository = authClientRepository;
        this.authorizationCodeRepository = authorizationCodeRepository;
        this.authTokenRepository = authTokenRepository;
        this.userService = userService;
    }

    @Transactional
    public String issueAuthorizationCode(String clientId, String clientSecret, String username, String password, String redirectUri) {
        AuthClient client = validateClient(clientId, clientSecret, redirectUri);
        SysUser user = userService.validateAndGet(username, password);

        AuthAuthorizationCode entity = new AuthAuthorizationCode();
        entity.setCode(randomToken(24));
        entity.setClientId(client.getClientId());
        entity.setUserId(user.getId());
        entity.setRedirectUri(redirectUri);
        entity.setExpiresAt(LocalDateTime.now().plusMinutes(2));
        entity.setConsumed(0);

        return authorizationCodeRepository.save(entity).getCode();
    }

    @Transactional
    public TokenPairResponse exchangeCode(String clientId, String clientSecret, String code, String redirectUri) {
        AuthClient client = validateClient(clientId, clientSecret, redirectUri);
        AuthAuthorizationCode authCode = authorizationCodeRepository.findByCode(code)
                .orElseThrow(() -> new BizException(4005, "code 无效"));

        if (authCode.getConsumed() != 0 || authCode.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BizException(4005, "code 无效或已过期");
        }
        if (!client.getClientId().equals(authCode.getClientId()) || !redirectUri.equals(authCode.getRedirectUri())) {
            throw new BizException(4006, "code 与 client/redirect 不匹配");
        }

        authCode.setConsumed(1);
        authorizationCodeRepository.save(authCode);

        AuthToken token = new AuthToken();
        token.setAccessToken(randomToken(32));
        token.setRefreshToken(randomToken(36));
        token.setClientId(clientId);
        token.setUserId(authCode.getUserId());
        token.setAccessExpiresAt(LocalDateTime.now().plusMinutes(30));
        token.setRefreshExpiresAt(LocalDateTime.now().plusDays(7));
        token.setRevoked(0);
        authTokenRepository.save(token);

        return new TokenPairResponse(token.getAccessToken(), token.getRefreshToken(), 1800L);
    }

    @Transactional
    public TokenPairResponse refresh(String clientId, String clientSecret, String refreshToken) {
        validateClient(clientId, clientSecret, null);

        AuthToken token = authTokenRepository.findByRefreshTokenAndRevoked(refreshToken, 0)
                .orElseThrow(() -> new BizException(4008, "refresh_token 无效"));

        if (!clientId.equals(token.getClientId()) || token.getRefreshExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BizException(4008, "refresh_token 无效或已过期");
        }

        token.setAccessToken(randomToken(32));
        token.setAccessExpiresAt(LocalDateTime.now().plusMinutes(30));
        authTokenRepository.save(token);
        return new TokenPairResponse(token.getAccessToken(), token.getRefreshToken(), 1800L);
    }

    @Transactional
    public void logout(String accessToken) {
        AuthToken token = authTokenRepository.findByAccessTokenAndRevoked(accessToken, 0)
                .orElseThrow(() -> new BizException(4011, "token 无效"));
        token.setRevoked(1);
        authTokenRepository.save(token);
    }

    public Long getUserIdByAccessToken(String accessToken) {
        AuthToken token = authTokenRepository.findByAccessTokenAndRevoked(accessToken, 0)
                .orElseThrow(() -> new BizException(4011, "token 无效"));
        if (token.getAccessExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BizException(4012, "token 已过期");
        }
        return token.getUserId();
    }

    private AuthClient validateClient(String clientId, String clientSecret, String redirectUri) {
        AuthClient client = authClientRepository.findByClientIdAndStatus(clientId, 1)
                .orElseThrow(() -> new BizException(4004, "非法 client"));

        if (!client.getClientSecret().equals(clientSecret)) {
            throw new BizException(4004, "非法 client");
        }

        if (redirectUri != null) {
            String[] allowed = client.getRedirectUris().split(",");
            boolean matched = false;
            for (String item : allowed) {
                if (redirectUri.equals(item.trim())) {
                    matched = true;
                    break;
                }
            }
            if (!matched) {
                throw new BizException(4004, "redirect_uri 不被允许");
            }
        }
        return client;
    }

    private String randomToken(int bytesLength) {
        byte[] bytes = new byte[bytesLength];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
