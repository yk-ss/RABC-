package com.example.keti.security;

import com.example.keti.entity.SysUser;
import com.example.keti.service.UserService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtTokenProvider jwtTokenProvider;
    private final UserService userService;
    private final TokenSessionService tokenSessionService;
    private final AiRiskEngine aiRiskEngine;
    private final RiskDecisionEngine riskDecisionEngine;
    private final AccessAuditLogService accessAuditLogService;
    private final SecondaryAuthService secondaryAuthService;

    public JwtAuthenticationFilter(JwtTokenProvider jwtTokenProvider,
                                   UserService userService,
                                   TokenSessionService tokenSessionService,
                                   AiRiskEngine aiRiskEngine,
                                   RiskDecisionEngine riskDecisionEngine,
                                   AccessAuditLogService accessAuditLogService,
                                   SecondaryAuthService secondaryAuthService) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.userService = userService;
        this.tokenSessionService = tokenSessionService;
        this.aiRiskEngine = aiRiskEngine;
        this.riskDecisionEngine = riskDecisionEngine;
        this.accessAuditLogService = accessAuditLogService;
        this.secondaryAuthService = secondaryAuthService;
    }

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        String uri = request.getRequestURI();
        return "OPTIONS".equalsIgnoreCase(request.getMethod())
                || "/api/auth/login".equals(uri)
                || "/api/auth/captcha".equals(uri)
                || "/api/auth/sso/login".equals(uri)
                || "/api/auth/sso/token".equals(uri)
                || "/api/sso/callback".equals(uri);
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (StringUtils.hasText(header) && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            try {
                Claims claims = jwtTokenProvider.parseClaims(token);
                String tokenId = claims.getId();
                
                // Skip Redis check if Redis is unavailable - allow token to work
                boolean tokenRevoked = false;
                try {
                    tokenRevoked = tokenSessionService.isTokenRevoked(tokenId);
                } catch (Exception redisEx) {
                    log.warn("Redis unavailable, skipping token revocation check: {}", redisEx.getMessage());
                }
                
                if (tokenRevoked) {
                    writeUnauthorizedResponse(response, "Token已失效，请重新登录");
                    return;
                }

                Long userId = Long.valueOf(claims.getSubject());
                SysUser user = userService.getById(userId);
                if (user == null) {
                    writeUnauthorizedResponse(response, "用户不存在或已禁用");
                    return;
                }
                
                List<SimpleGrantedAuthority> authorities = user.getPermissions().stream()
                        .map(SimpleGrantedAuthority::new)
                        .collect(Collectors.toList());
                Authentication authentication = new UsernamePasswordAuthenticationToken(
                        user.getUsername(), null, authorities);
                ((UsernamePasswordAuthenticationToken) authentication)
                        .setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
                CurrentUser.set(user);

                int score = aiRiskEngine.scoreApi(request, user.getPermissions());
                RiskDecision decision = riskDecisionEngine.decide(score);
                accessAuditLogService.log(userId, request, decision);
                if (decision.action() == RiskAction.BLOCK) {
                    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    return;
                }
                if (decision.action() == RiskAction.CHALLENGE) {
                    String pass = request.getHeader("X-Auth-Challenge-Pass");
                    if (!secondaryAuthService.validateAccessPass(userId, pass)) {
                        response.setStatus(428);
                        response.setHeader("X-Auth-Challenge", "required");
                        return;
                    }
                }
            } catch (ExpiredJwtException e) {
                writeUnauthorizedResponse(response, "Token已过期，请重新登录");
                return;
            } catch (JwtException e) {
                writeUnauthorizedResponse(response, "Token无效");
                return;
            } catch (Exception e) {
                log.error("Authentication error: {}", e.getMessage(), e);
                writeUnauthorizedResponse(response, "认证失败: " + e.getMessage());
                return;
            }
        }

        try {
            filterChain.doFilter(request, response);
        } finally {
            CurrentUser.clear();
        }
    }

    private void writeUnauthorizedResponse(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"code\":4010,\"message\":\"" + message + "\",\"data\":null}");
    }
}
