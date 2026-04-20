package com.example.keti.ai.service;

import com.example.keti.ai.config.AiProperties;
import com.example.keti.ai.dto.AiChatMessageItem;
import com.example.keti.ai.dto.AiChatResponse;
import com.example.keti.ai.dto.AiChatSessionItem;
import com.example.keti.common.BizException;
import com.example.keti.entity.AiChatMessage;
import com.example.keti.entity.AiChatSession;
import com.example.keti.repository.AiChatMessageRepository;
import com.example.keti.repository.AiChatSessionRepository;
import com.example.keti.security.CurrentUser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class AiChatService {

    private static final String ROLE_USER = "user";
    private static final String ROLE_ASSISTANT = "assistant";

    private final AiProperties aiProperties;
    private final AiChatSessionRepository sessionRepository;
    private final AiChatMessageRepository messageRepository;
    private final RestTemplate restTemplate;

    public AiChatService(AiProperties aiProperties,
                         AiChatSessionRepository sessionRepository,
                         AiChatMessageRepository messageRepository) {
        this.aiProperties = aiProperties;
        this.sessionRepository = sessionRepository;
        this.messageRepository = messageRepository;
        this.restTemplate = buildRestTemplate();
    }

    @Transactional
    public AiChatResponse chat(Long sessionId, String message) {
        Long userId = requireCurrentUserId();
        String userMessage = message.trim();

        AiChatSession session = getOrCreateSession(userId, sessionId, userMessage);
        saveMessage(session.getId(), ROLE_USER, userMessage);

        List<AiChatMessage> history = messageRepository.findBySessionIdOrderByIdAsc(session.getId());
        String reply = callModelWithHistory(history);

        saveMessage(session.getId(), ROLE_ASSISTANT, reply);

        List<AiChatMessageItem> messages = messageRepository.findBySessionIdOrderByIdAsc(session.getId())
                .stream()
                .map(m -> new AiChatMessageItem(m.getId(), m.getRole(), m.getContent()))
                .toList();

        return new AiChatResponse(session.getId(), reply, messages);
    }

    public List<AiChatSessionItem> listSessions() {
        Long userId = requireCurrentUserId();
        return sessionRepository.findByUserIdOrderByUpdatedAtDesc(userId)
                .stream()
                .map(s -> new AiChatSessionItem(s.getId(), s.getTitle(), s.getUpdatedAt()))
                .toList();
    }

    public List<AiChatMessageItem> getMessages(Long sessionId) {
        Long userId = requireCurrentUserId();
        ensureSessionOwnedByCurrentUser(sessionId, userId);
        return messageRepository.findBySessionIdOrderByIdAsc(sessionId)
                .stream()
                .map(m -> new AiChatMessageItem(m.getId(), m.getRole(), m.getContent()))
                .toList();
    }

    @Transactional
    public void deleteSession(Long sessionId) {
        if (sessionId == null) {
            throw new BizException(4704, "会话不存在或无权限");
        }
        Long userId = requireCurrentUserId();
        ensureSessionOwnedByCurrentUser(sessionId, userId);
        messageRepository.deleteBySessionId(sessionId);
        sessionRepository.deleteById(sessionId);
    }

    private AiChatSession getOrCreateSession(Long userId, Long sessionId, String firstMessage) {
        if (sessionId == null) {
            AiChatSession session = new AiChatSession();
            session.setUserId(userId);
            session.setTitle(buildTitle(firstMessage));
            return sessionRepository.save(session);
        }
        return sessionRepository.findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new BizException(4704, "会话不存在或无权限"));
    }

    private void ensureSessionOwnedByCurrentUser(Long sessionId, Long userId) {
        sessionRepository.findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new BizException(4704, "会话不存在或无权限"));
    }

    private Long requireCurrentUserId() {
        Long userId = CurrentUser.getId();
        if (userId == null) {
            throw new BizException(4010, "未登录或登录已失效");
        }
        return userId;
    }

    private void saveMessage(Long sessionId, String role, String content) {
        AiChatMessage message = new AiChatMessage();
        message.setSessionId(sessionId);
        message.setRole(role);
        message.setContent(content);
        messageRepository.save(message);
    }

    private String buildTitle(String text) {
        String t = text.trim();
        if (t.isEmpty()) return "新对话";
        return t.length() <= 20 ? t : t.substring(0, 20);
    }

    private String callModelWithHistory(List<AiChatMessage> history) {
        String apiKey = aiProperties.getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new BizException(4701, "AI API Key 未配置，请先设置 app.ai.api-key");
        }

        String url = buildChatUrl();
        log.info("[ai-chat] Calling AI API: url={}, model={}", url, aiProperties.getModel());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        applyAuthHeader(headers);

        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", "你是企业后台系统的智能管理助手，回答简洁准确，并给出可执行建议。"));
        for (AiChatMessage m : history) {
            if (m.getRole() == null || m.getContent() == null) continue;
            if (!ROLE_USER.equals(m.getRole()) && !ROLE_ASSISTANT.equals(m.getRole())) continue;
            messages.add(Map.of("role", m.getRole(), "content", m.getContent()));
        }

        Map<String, Object> body = Map.of(
                "model", aiProperties.getModel(),
                "messages", messages
        );

        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    new HttpEntity<>(body, headers),
                    new ParameterizedTypeReference<>() {}
            );

            Object choicesObj = response.getBody() == null ? null : response.getBody().get("choices");
            if (!(choicesObj instanceof List<?> choices) || choices.isEmpty()) {
                throw new BizException(4702, "AI 返回内容为空");
            }
            Object first = choices.get(0);
            if (!(first instanceof Map<?, ?> firstMap)) {
                throw new BizException(4702, "AI 返回格式异常");
            }
            Object messageObj = firstMap.get("message");
            if (!(messageObj instanceof Map<?, ?> messageMap)) {
                throw new BizException(4702, "AI 返回格式异常");
            }
            Object content = messageMap.get("content");
            if (content == null) {
                throw new BizException(4702, "AI 返回内容为空");
            }
            return content.toString();
        } catch (BizException e) {
            throw e;
        } catch (HttpClientErrorException e) {
            int status = e.getStatusCode().value();
            String responseBody = e.getResponseBodyAsString();
            if (status == 402) {
                throw new BizException(4707, "DeepSeek 账户余额不足（402）。请先充值或更换可用 API Key。");
            }
            if (status == 401 || status == 403) {
                throw new BizException(4708, "DeepSeek 鉴权失败（" + status + "）。请检查 API Key 是否正确、是否有权限。");
            }
            throw new BizException(4703, "调用 AI 服务失败（" + status + "）: " + responseBody);
        } catch (ResourceAccessException e) {
            String msg = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
            if (msg.contains("read timed out") || msg.contains("timeout")) {
                throw new BizException(4709, "调用 AI 服务超时，请稍后重试");
            }
            throw new BizException(4703, "调用 AI 服务失败: " + e.getMessage());
        } catch (Exception e) {
            throw new BizException(4703, "调用 AI 服务失败: " + e.getMessage());
        }
    }

    private RestTemplate buildRestTemplate() {
        int timeoutMs = aiProperties.getTimeoutMs() == null ? 30000 : aiProperties.getTimeoutMs();
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeoutMs);
        factory.setReadTimeout(timeoutMs);
        return new RestTemplate(factory);
    }

    private String buildChatUrl() {
        String baseUrl = aiProperties.getBaseUrl() == null ? "" : aiProperties.getBaseUrl().trim();
        String chatPath = aiProperties.getChatPath() == null ? "" : aiProperties.getChatPath().trim();
        if (baseUrl.isEmpty()) {
            throw new BizException(4705, "AI baseUrl 未配置，请先设置 app.ai.base-url");
        }
        if (chatPath.isEmpty()) {
            throw new BizException(4706, "AI chatPath 未配置，请先设置 app.ai.chat-path");
        }
        if (baseUrl.endsWith("/")) baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        if (!chatPath.startsWith("/")) chatPath = "/" + chatPath;
        return baseUrl + chatPath;
    }

    private void applyAuthHeader(HttpHeaders headers) {
        String authHeader = aiProperties.getAuthHeader() == null ? "Authorization" : aiProperties.getAuthHeader().trim();
        String authPrefix = aiProperties.getAuthPrefix() == null ? "Bearer" : aiProperties.getAuthPrefix().trim();
        String apiKey = aiProperties.getApiKey().trim();
        String headerValue = authPrefix.isEmpty() ? apiKey : (authPrefix + " " + apiKey);
        headers.set(authHeader, headerValue);
    }
}
