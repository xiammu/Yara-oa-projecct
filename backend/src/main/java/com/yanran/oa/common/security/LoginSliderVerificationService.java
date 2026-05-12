package com.yanran.oa.common.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class LoginSliderVerificationService {

    public static final String LOGIN_ACTION = "AUTH_LOGIN";

    private static final int MIN_SLIDE_PERCENT = 98;
    private static final long MIN_ELAPSED_MS = 500L;
    private static final long CHALLENGE_EXPIRE_SECONDS = 180L;
    private static final long TICKET_EXPIRE_SECONDS = 600L;

    private final ConcurrentHashMap<String, SliderChallenge> challengeStore = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, VerifyTicket> ticketStore = new ConcurrentHashMap<>();

    public Map<String, Object> createChallenge(String action, HttpServletRequest request) {
        clearExpired();
        String normalizedAction = normalizeAction(action);
        String challengeId = randomToken();
        SliderChallenge challenge = new SliderChallenge(
                challengeId,
                normalizedAction,
                clientFingerprint(request),
                LocalDateTime.now().plusSeconds(CHALLENGE_EXPIRE_SECONDS)
        );
        challengeStore.put(challengeId, challenge);
        return ok(Map.of(
                "challengeId", challengeId,
                "action", normalizedAction,
                "expireInSeconds", CHALLENGE_EXPIRE_SECONDS
        ));
    }

    public Map<String, Object> verifyChallenge(
            String action,
            String challengeId,
            Integer slidePercent,
            Long elapsedMs,
            HttpServletRequest request
    ) {
        clearExpired();
        String normalizedAction = normalizeAction(action);
        if (isBlank(challengeId)) {
            return fail("缺少滑块挑战信息");
        }
        SliderChallenge challenge = challengeStore.get(challengeId.trim());
        if (challenge == null || challenge.expireAt().isBefore(LocalDateTime.now())) {
            challengeStore.remove(challengeId.trim());
            return fail("滑块挑战已失效，请刷新后重试");
        }
        if (!normalizedAction.equals(challenge.action())) {
            return fail("滑块验证场景不匹配，请重新验证");
        }
        if (!challenge.fingerprint().equals(clientFingerprint(request))) {
            return fail("滑块验证环境发生变化，请重新验证");
        }
        if (slidePercent == null || slidePercent < MIN_SLIDE_PERCENT) {
            return fail("请将滑块拖动到最右侧完成验证");
        }
        if (elapsedMs == null || elapsedMs < MIN_ELAPSED_MS) {
            return fail("滑块行为过快，请重新尝试");
        }

        String verifyToken = randomToken();
        VerifyTicket ticket = new VerifyTicket(
                verifyToken,
                challenge.challengeId(),
                normalizedAction,
                challenge.fingerprint(),
                LocalDateTime.now().plusSeconds(TICKET_EXPIRE_SECONDS)
        );
        ticketStore.put(verifyToken, ticket);
        return ok(Map.of(
                "verifyToken", verifyToken,
                "challengeId", challenge.challengeId(),
                "action", normalizedAction,
                "expireInSeconds", TICKET_EXPIRE_SECONDS
        ));
    }

    public String validate(String action, String challengeId, String verifyToken, HttpServletRequest request) {
        clearExpired();
        String normalizedAction = normalizeAction(action);
        if (isBlank(challengeId) || isBlank(verifyToken)) {
            return "请先完成滑块安全验证";
        }
        VerifyTicket ticket = ticketStore.get(verifyToken.trim());
        if (ticket == null || ticket.expireAt().isBefore(LocalDateTime.now())) {
            ticketStore.remove(verifyToken.trim());
            return "滑块验证已过期，请重新验证";
        }
        if (!normalizedAction.equals(ticket.action())) {
            return "滑块验证场景不匹配，请重新验证";
        }
        if (!challengeId.trim().equals(ticket.challengeId())) {
            return "滑块验证参数异常，请重新验证";
        }
        if (!ticket.fingerprint().equals(clientFingerprint(request))) {
            return "滑块验证环境已变化，请重新验证";
        }
        SliderChallenge challenge = challengeStore.get(challengeId.trim());
        if (challenge == null || challenge.expireAt().isBefore(LocalDateTime.now())) {
            challengeStore.remove(challengeId.trim());
            return "滑块挑战已失效，请重新验证";
        }
        return null;
    }

    private void clearExpired() {
        LocalDateTime now = LocalDateTime.now();
        challengeStore.entrySet().removeIf(entry -> entry.getValue().expireAt().isBefore(now));
        ticketStore.entrySet().removeIf(entry -> entry.getValue().expireAt().isBefore(now));
    }

    private String normalizeAction(String action) {
        if (isBlank(action)) {
            return LOGIN_ACTION;
        }
        String normalized = action.trim().toUpperCase(Locale.ROOT);
        return normalized.length() > 64 ? LOGIN_ACTION : normalized;
    }

    private String clientFingerprint(HttpServletRequest request) {
        String userAgent = safe(request.getHeader("User-Agent"));
        String clientIp = resolveClientIp(request);
        String raw = clientIp + "|" + userAgent;
        return sha256(raw);
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (!isBlank(forwarded)) {
            String[] parts = forwarded.split(",");
            if (parts.length > 0 && !parts[0].trim().isEmpty()) {
                return parts[0].trim();
            }
        }
        return safe(request.getRemoteAddr());
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(safe(value).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            return Integer.toHexString(safe(value).hashCode());
        }
    }

    private String randomToken() {
        String randomSuffix = Integer.toHexString(ThreadLocalRandom.current().nextInt());
        return UUID.randomUUID().toString().replace("-", "") + randomSuffix;
    }

    private Map<String, Object> ok(Map<String, Object> data) {
        return Map.of("code", 200, "msg", "ok", "data", data);
    }

    private Map<String, Object> fail(String msg) {
        return Map.of("code", 400, "msg", msg, "data", Map.of());
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private record SliderChallenge(
            String challengeId,
            String action,
            String fingerprint,
            LocalDateTime expireAt
    ) {
    }

    private record VerifyTicket(
            String verifyToken,
            String challengeId,
            String action,
            String fingerprint,
            LocalDateTime expireAt
    ) {
    }
}
