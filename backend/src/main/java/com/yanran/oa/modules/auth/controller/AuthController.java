package com.yanran.oa.modules.auth.controller;

import com.yanran.oa.common.security.AuditOperation;
import com.yanran.oa.common.security.LoginSliderVerificationService;
import com.yanran.oa.common.security.RequirePermission;
import com.yanran.oa.modules.auth.service.MobileAuthService;
import com.yanran.oa.modules.auth.service.SysAuthTokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@Validated
public class AuthController {
    private final MobileAuthService mobileAuthService;
    private final SysAuthTokenService authTokenService;
    private final LoginSliderVerificationService sliderVerificationService;

    public AuthController(
            MobileAuthService mobileAuthService,
            SysAuthTokenService authTokenService,
            LoginSliderVerificationService sliderVerificationService
    ) {
        this.mobileAuthService = mobileAuthService;
        this.authTokenService = authTokenService;
        this.sliderVerificationService = sliderVerificationService;
    }

    @PostMapping("/api/auth/security/slider/challenge")
    public Map<String, Object> sliderChallenge(@RequestBody(required = false) SliderChallengeRequest body, HttpServletRequest request) {
        return sliderVerificationService.createChallenge(body == null ? null : body.action(), request);
    }

    @PostMapping("/api/auth/security/slider/verify")
    public Map<String, Object> sliderVerify(@Valid @RequestBody SliderVerifyRequest body, HttpServletRequest request) {
        return sliderVerificationService.verifyChallenge(
                body.action(),
                body.challengeId(),
                body.slidePercent(),
                body.elapsedMs(),
                request
        );
    }

    @PostMapping("/api/login")
    @AuditOperation(module = "auth", action = "login-password", name = "账号密码登录", bizType = "AUTH")
    public Map<String, Object> login(@Valid @RequestBody LoginRequest body, HttpServletRequest request) {
        String verifyMessage = sliderVerificationService.validate(
                LoginSliderVerificationService.LOGIN_ACTION,
                body.challengeId(),
                body.verifyToken(),
                request
        );
        if (verifyMessage != null) {
            return fail(verifyMessage);
        }
        return mobileAuthService.loginByUsernamePassword(body.username(), body.password(), body.tenantId());
    }

    @PostMapping("/api/auth/sms/send")
    @AuditOperation(module = "auth", action = "send-sms-code", name = "发送短信验证码", bizType = "AUTH")
    public Map<String, Object> sendSmsCode(@Valid @RequestBody SendSmsCodeRequest body, HttpServletRequest request) {
        String verifyMessage = sliderVerificationService.validate(
                LoginSliderVerificationService.LOGIN_ACTION,
                body.challengeId(),
                body.verifyToken(),
                request
        );
        if (verifyMessage != null) {
            return fail(verifyMessage);
        }
        return mobileAuthService.sendSmsCode(body.mobile(), body.bizType(), body.tenantId(), body.tenantCode(), body.inviteCode());
    }

    @PostMapping("/api/auth/login/mobile-code")
    @AuditOperation(module = "auth", action = "login-mobile-code", name = "手机号验证码登录", bizType = "AUTH")
    public Map<String, Object> loginByMobileCode(@Valid @RequestBody MobileCodeLoginRequest body, HttpServletRequest request) {
        String verifyMessage = sliderVerificationService.validate(
                LoginSliderVerificationService.LOGIN_ACTION,
                body.challengeId(),
                body.verifyToken(),
                request
        );
        if (verifyMessage != null) {
            return fail(verifyMessage);
        }
        return mobileAuthService.loginByMobileCode(body.mobile(), body.code(), body.tenantId());
    }

    @PostMapping("/api/auth/login/mobile-password")
    @AuditOperation(module = "auth", action = "login-mobile-password", name = "手机号密码登录", bizType = "AUTH")
    public Map<String, Object> loginByMobilePassword(@Valid @RequestBody MobilePasswordLoginRequest body, HttpServletRequest request) {
        String verifyMessage = sliderVerificationService.validate(
                LoginSliderVerificationService.LOGIN_ACTION,
                body.challengeId(),
                body.verifyToken(),
                request
        );
        if (verifyMessage != null) {
            return fail(verifyMessage);
        }
        return mobileAuthService.loginByMobilePassword(body.mobile(), body.password(), body.tenantId());
    }

    @PostMapping("/api/auth/register")
    @AuditOperation(module = "auth", action = "register", name = "手机号注册", bizType = "AUTH")
    public Map<String, Object> register(@Valid @RequestBody RegisterRequest body, HttpServletRequest request) {
        String verifyMessage = sliderVerificationService.validate(
                LoginSliderVerificationService.LOGIN_ACTION,
                body.challengeId(),
                body.verifyToken(),
                request
        );
        if (verifyMessage != null) {
            return fail(verifyMessage);
        }
        return mobileAuthService.register(
                body.mobile(),
                body.code(),
                body.realName(),
                body.password(),
                body.mode(),
                body.tenantName(),
                body.tenantCode(),
                body.joinTenantId(),
                body.joinTenantCode(),
                body.inviteCode()
        );
    }

    @PostMapping("/api/auth/invites")
    @RequirePermission(value = {"user:create"}, message = "无权邀请成员")
    @AuditOperation(module = "auth", action = "invite-user", name = "手机号邀请成员", bizType = "AUTH", permission = "user:create")
    public Map<String, Object> createInvite(@Valid @RequestBody InviteRequest body) {
        return mobileAuthService.inviteUser(
                body.tenantId(),
                body.mobile(),
                body.realName(),
                body.deptId(),
                body.roleIds(),
                body.expireDays(),
                body.remark()
        );
    }

    @GetMapping("/api/auth/mobile/tenants")
    public Map<String, Object> mobileTenants(@RequestParam @Pattern(regexp = "^(\\+?\\d{7,20})$", message = "手机号格式不正确") String mobile) {
        return mobileAuthService.tenantOptionsByMobile(mobile);
    }

    @PostMapping("/api/auth/miniapp/wechat-mobile")
    @AuditOperation(module = "auth", action = "miniapp-login", name = "小程序手机号登录", bizType = "AUTH")
    public Map<String, Object> miniappLogin(@Valid @RequestBody MiniappLoginRequest body, HttpServletRequest request) {
        String verifyMessage = sliderVerificationService.validate(
                LoginSliderVerificationService.LOGIN_ACTION,
                body.challengeId(),
                body.verifyToken(),
                request
        );
        if (verifyMessage != null) {
            return fail(verifyMessage);
        }
        return mobileAuthService.miniappLogin(body.mobile(), body.tenantId(), body.unionId(), body.openId(), body.appId());
    }

    @PostMapping("/api/auth/miniapp/bind-mobile")
    @AuditOperation(module = "auth", action = "miniapp-bind-mobile", name = "小程序绑定手机号", bizType = "AUTH")
    public Map<String, Object> miniappBindMobile(@Valid @RequestBody MiniappBindMobileRequest body) {
        return mobileAuthService.bindWechatMobile(body.mobile(), body.unionId(), body.openId(), body.appId());
    }

    @PostMapping("/api/auth/accounts/merge/candidates")
    @AuditOperation(module = "auth", action = "account-merge-candidates", name = "账号合并候选", bizType = "AUTH")
    public Map<String, Object> mergeCandidates(@Valid @RequestBody MergeCandidatesRequest body) {
        return mobileAuthService.mergeCandidates(body.mobile());
    }

    @PostMapping("/api/auth/accounts/merge")
    @AuditOperation(module = "auth", action = "account-merge", name = "账号合并执行", bizType = "AUTH")
    public Map<String, Object> mergeAccounts(@Valid @RequestBody MergeAccountsRequest body) {
        return mobileAuthService.mergeAccounts(body.mobile(), body.primaryUserId(), body.secondaryUserIds());
    }

    @PostMapping("/api/logout")
    public Map<String, Object> logout(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            authTokenService.invalidate(authorization.substring(7).trim());
        }
        return Map.of("code", 200, "msg", "ok", "data", Map.of());
    }

    private Map<String, Object> fail(String msg) {
        return Map.of("code", 400, "msg", msg, "data", Map.of());
    }

    public record SliderChallengeRequest(
            @Size(max = 64) String action
    ) {
    }

    public record SliderVerifyRequest(
            @Size(max = 64) String action,
            @NotBlank @Size(max = 128) String challengeId,
            @NotNull Integer slidePercent,
            @NotNull Long elapsedMs
    ) {
    }

    public record LoginRequest(
            @NotBlank @Size(max = 64) String username,
            @NotBlank @Size(max = 128) String password,
            Long tenantId,
            @Size(max = 128) String challengeId,
            @Size(max = 256) String verifyToken
    ) {
    }

    public record SendSmsCodeRequest(
            @NotBlank @Pattern(regexp = "^(\\+?\\d{7,20})$", message = "手机号格式不正确") String mobile,
            @Size(max = 32) String bizType,
            Long tenantId,
            @Size(max = 64) String tenantCode,
            @Size(max = 32) String inviteCode,
            @Size(max = 128) String challengeId,
            @Size(max = 256) String verifyToken
        ) {
    }

    public record MobileCodeLoginRequest(
            @NotBlank @Pattern(regexp = "^(\\+?\\d{7,20})$", message = "手机号格式不正确") String mobile,
            @NotBlank @Size(min = 4, max = 10) String code,
            Long tenantId,
            @Size(max = 128) String challengeId,
            @Size(max = 256) String verifyToken
    ) {
    }

    public record MobilePasswordLoginRequest(
            @NotBlank @Pattern(regexp = "^(\\+?\\d{7,20})$", message = "手机号格式不正确") String mobile,
            @NotBlank @Size(max = 128) String password,
            Long tenantId,
            @Size(max = 128) String challengeId,
            @Size(max = 256) String verifyToken
    ) {
    }

    public record RegisterRequest(
            @NotBlank @Pattern(regexp = "^(\\+?\\d{7,20})$", message = "手机号格式不正确") String mobile,
            @NotBlank @Size(min = 4, max = 10) String code,
            @NotBlank @Size(max = 64) String realName,
            @Size(max = 128) String password,
            @Size(max = 16) String mode,
            @Size(max = 100) String tenantName,
            @Size(max = 64) String tenantCode,
            Long joinTenantId,
            @Size(max = 64) String joinTenantCode,
            @Size(max = 32) String inviteCode,
            @Size(max = 128) String challengeId,
            @Size(max = 256) String verifyToken
    ) {
    }

    public record InviteRequest(
            @NotNull Long tenantId,
            @NotBlank @Pattern(regexp = "^(\\+?\\d{7,20})$", message = "手机号格式不正确") String mobile,
            @Size(max = 64) String realName,
            Long deptId,
            List<Long> roleIds,
            Integer expireDays,
            @Size(max = 255) String remark
    ) {
    }

    public record MiniappLoginRequest(
            @Pattern(regexp = "^(\\+?\\d{7,20})$", message = "手机号格式不正确") String mobile,
            Long tenantId,
            @Size(max = 128) String openId,
            @Size(max = 128) String unionId,
            @Size(max = 64) String appId,
            @Size(max = 128) String challengeId,
            @Size(max = 256) String verifyToken
    ) {
    }

    public record MiniappBindMobileRequest(
            @NotBlank @Pattern(regexp = "^(\\+?\\d{7,20})$", message = "手机号格式不正确") String mobile,
            @Size(max = 128) String openId,
            @Size(max = 128) String unionId,
            @Size(max = 64) String appId
    ) {
    }

    public record MergeCandidatesRequest(
            @NotBlank @Pattern(regexp = "^(\\+?\\d{7,20})$", message = "手机号格式不正确") String mobile
    ) {
    }

    public record MergeAccountsRequest(
            @NotBlank @Pattern(regexp = "^(\\+?\\d{7,20})$", message = "手机号格式不正确") String mobile,
            @NotNull Long primaryUserId,
            List<Long> secondaryUserIds
    ) {
    }
}
