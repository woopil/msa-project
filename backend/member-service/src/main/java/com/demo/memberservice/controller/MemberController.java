package com.demo.memberservice.controller;

import com.demo.memberservice.dto.*;
import com.demo.memberservice.entity.Role;
import com.demo.memberservice.service.MemberService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/members")
public class MemberController {

    private final MemberService memberService;

    public MemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    @PostMapping("/signup")
    public MemberResponse signup(@RequestBody SignupRequest req) {
        return memberService.signup(req);
    }

    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest req) {
        log.info("Login requested: loginId={}", req.loginId());
        return memberService.login(req);
    }

    @PostMapping("/refresh")
    public LoginResponse refresh(@RequestBody RefreshTokenRequest req) {
        return memberService.refresh(req);
    }

    @PostMapping("/logout")
    public String logout(@RequestHeader("X-User-Id") String userId) {
        memberService.logout(Long.parseLong(userId));
        return "로그아웃 완료";
    }

    @GetMapping("/{id}")
    public MemberResponse get(@PathVariable Long id) {
        log.debug("Get member requested: id={}", id);
        return memberService.findById(id);
    }

    @GetMapping
    public List<MemberResponse> getMembers(@RequestParam List<Long> ids) {
        log.debug("Get members requested: ids={}", ids);
        return memberService.findByIds(ids);
    }

    @GetMapping("/admin")
    public List<MemberManagementResponse> getManagedMembers(
            @RequestHeader("X-User-Role") String role,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "false") boolean deleted,
            @RequestParam(required = false) String status
    ) {
        validateAdminOrManager(role);
        log.debug("Get managed members requested: keyword={}, deleted={}, status={}", keyword, deleted, status);
        return memberService.findManagedMembers(keyword, deleted, status);
    }

    @PatchMapping("/admin/{id}/role")
    public MemberManagementResponse updateMemberRole(
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader("X-User-Role") String role,
            @PathVariable Long id,
            @RequestBody MemberRoleUpdateRequest request
    ) {
        validateAdmin(role);
        return memberService.updateRole(id, request, Long.parseLong(userId));
    }

    @PatchMapping("/admin/{id}/suspension")
    public MemberManagementResponse updateMemberSuspension(
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader("X-User-Role") String role,
            @PathVariable Long id,
            @RequestBody MemberSuspensionRequest request
    ) {
        validateAdminOrManager(role);
        return memberService.updateSuspension(id, request, Long.parseLong(userId));
    }

    @GetMapping("/admin/{id}/status-history")
    public List<MemberStatusHistoryResponse> getMemberStatusHistories(
            @RequestHeader("X-User-Role") String role,
            @PathVariable Long id
    ) {
        validateAdminOrManager(role);
        return memberService.findStatusHistories(id);
    }

    @DeleteMapping("/admin/{id}")
    public String deleteMember(
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader("X-User-Role") String role,
            @PathVariable Long id,
            @RequestBody(required = false) MemberDeleteRequest request
    ) {
        validateAdmin(role);
        memberService.deleteMember(id, request, Long.parseLong(userId));
        return "삭제 완료";
    }

    @PatchMapping("/admin/{id}/restore")
    public MemberManagementResponse restoreMember(
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader("X-User-Role") String role,
            @PathVariable Long id,
            @RequestBody(required = false) MemberRestoreRequest request
    ) {
        validateAdmin(role);
        return memberService.restoreMember(id, request, Long.parseLong(userId));
    }

    private void validateAdmin(String role) {
        if (!Role.from(role).isAdmin()) {
            throw new AccessDeniedException("관리자 권한이 필요합니다.");
        }
    }

    private void validateAdminOrManager(String role) {
        if (!Role.from(role).canManageMembers()) {
            throw new AccessDeniedException("관리자 또는 담당자 권한이 필요합니다.");
        }
    }
}
