package com.demo.memberservice.service;

import com.demo.memberservice.common.JwtTokenProvider;
import com.demo.memberservice.dto.*;
import com.demo.memberservice.entity.Member;
import com.demo.memberservice.entity.MemberStatus;
import com.demo.memberservice.entity.MemberStatusAction;
import com.demo.memberservice.entity.MemberStatusHistory;
import com.demo.memberservice.entity.Role;
import com.demo.memberservice.repository.MemberRepository;
import com.demo.memberservice.repository.MemberStatusHistoryRepository;
import com.demo.memberservice.repository.RefreshTokenRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
public class MemberService {

    private final MemberRepository memberRepository;
    private final MemberStatusHistoryRepository memberStatusHistoryRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final long refreshExpiration;
    private final PasswordEncoder passwordEncoder;

    public MemberService(
            MemberRepository memberRepository,
            MemberStatusHistoryRepository memberStatusHistoryRepository,
            RefreshTokenRepository refreshTokenRepository,
            JwtTokenProvider jwtTokenProvider,
            @Value("${jwt.refresh-expiration}") long refreshExpiration,
            PasswordEncoder passwordEncoder
    ) {
        this.memberRepository = memberRepository;
        this.memberStatusHistoryRepository = memberStatusHistoryRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtTokenProvider = jwtTokenProvider;
        this.refreshExpiration = refreshExpiration;
        this.passwordEncoder = passwordEncoder;
    }

    // 회원가입
    public MemberResponse signup(SignupRequest req) {
        String loginId = normalizeIdentifier(req.loginId());
        String email = normalizeIdentifier(req.email());

        memberRepository.findByLoginId(loginId)
                .ifPresent(member -> { throw new IllegalArgumentException("이미 존재하는 아이디입니다."); });


        Member member = new Member(loginId, passwordEncoder.encode(req.password()), req.name(), email, Role.USER);

        memberRepository.save(member);

        log.info("Member signed up: id={}, loginId={}, role={}", member.getId(), member.getLoginId(), member.getRole());
        return new MemberResponse(
                member.getId(),
                member.getLoginId(),
                member.getName(),
                member.getEmail(),
                member.getRole().name()
        );
    }

    public LoginResponse login(LoginRequest req) {
        String loginId = normalizeIdentifier(req.loginId());

        Member member = memberRepository.findByLoginId(loginId)
                .orElse(null);

        if (member == null) {
            log.warn("Login failed: loginId={}, reason=member_not_found", loginId);
            throw new BadCredentialsException("아이디 또는 비밀번호가 올바르지 않습니다.");
        }

        if (member.isDeleted()) {
            log.warn("Login failed: memberId={}, loginId={}, reason=deleted", member.getId(), member.getLoginId());
            throw new BadCredentialsException("아이디 또는 비밀번호가 올바르지 않습니다.");
        }

        if (!passwordEncoder.matches(req.password(), member.getPassword())) {
            log.warn("Login failed: loginId={}, reason=invalid_password", loginId);
            throw new BadCredentialsException("아이디 또는 비밀번호가 올바르지 않습니다.");
        }

        if (member.isSuspended()) {
            log.warn("Login failed: memberId={}, loginId={}, reason=suspended", member.getId(), member.getLoginId());
            throw new BadCredentialsException("일시정지된 계정입니다.");
        }

        // 로그인 시점에 유효 토근, 재발급 토근 동시에 발급
        String accessToken = jwtTokenProvider.createAccessToken(
                member.getId(),
                member.getLoginId(),
                member.getName(),
                member.getRole().name()
        );
        String refreshToken = jwtTokenProvider.createRefreshToken(member.getId(), member.getLoginId());

        refreshTokenRepository.save(member.getId(), refreshToken, refreshExpiration);
        log.info("Login succeeded: memberId={}, loginId={}", member.getId(), member.getLoginId());
        return new LoginResponse(accessToken, refreshToken);
    }

    private String normalizeIdentifier(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }


    // 재발급 토근 검증
    @Transactional
    public LoginResponse refresh(RefreshTokenRequest request) {
        Claims claims;
        try {
            claims = jwtTokenProvider.parseClaims(request.refreshToken());
        } catch (JwtException | IllegalArgumentException e) {
            log.warn("Token refresh failed: reason=invalid_refresh_token");
            throw new BadCredentialsException("로그인이 만료되었습니다. 다시 로그인해 주세요.");
        }

        String type = String.valueOf(claims.get("type"));
        if (!"refresh".equals(type)) {
            log.warn("Token refresh failed: reason=invalid_token_type, tokenType={}", type);
            throw new BadCredentialsException("로그인이 만료되었습니다. 다시 로그인해 주세요.");
        }

        Long memberId = Long.valueOf(claims.getSubject());

        String savedToken = refreshTokenRepository.findByMemberId(memberId)
                .orElse(null);

        if (savedToken == null) {
            log.warn("Token refresh failed: memberId={}, reason=refresh_token_not_found", memberId);
            throw new BadCredentialsException("로그인이 만료되었습니다. 다시 로그인해 주세요.");
        }

        if (!savedToken.equals(request.refreshToken())) {
            log.warn("Token refresh failed: memberId={}, reason=refresh_token_mismatch", memberId);
            throw new BadCredentialsException("로그인이 만료되었습니다. 다시 로그인해 주세요.");
        }

        Member member = memberRepository.findById(memberId)
                .orElse(null);

        if (member == null || member.isDeleted()) {
            refreshTokenRepository.delete(memberId);
            log.warn("Token refresh failed: memberId={}, reason={}", memberId, member == null ? "member_not_found" : "deleted");
            throw new BadCredentialsException("로그인이 만료되었습니다. 다시 로그인해 주세요.");
        }

        if (member.isSuspended()) {
            refreshTokenRepository.delete(member.getId());
            log.warn("Token refresh failed: memberId={}, reason=suspended", member.getId());
            throw new BadCredentialsException("일시정지된 계정입니다.");
        }

        String newAccessToken = jwtTokenProvider.createAccessToken(
                member.getId(),
                member.getLoginId(),
                member.getName(),
                member.getRole().name()
        );
        String newRefreshToken = jwtTokenProvider.createRefreshToken(member.getId(), member.getLoginId());

        refreshTokenRepository.save(member.getId(), newRefreshToken, refreshExpiration);
        log.info("Token refreshed: memberId={}, loginId={}, role={}", member.getId(), member.getLoginId(), member.getRole());

        return new LoginResponse(newAccessToken, newRefreshToken);
    }

    // 재발급 토근 삭제
    public void logout(Long memberId) {
        refreshTokenRepository.delete(memberId);
    }

    public MemberResponse findById(Long id) {

        Member member = memberRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("회원이 존재하지 않습니다."));

        return toMemberResponse(member);
    }

    public List<MemberResponse> findByIds(List<Long> ids) {
        List<Member> members = memberRepository.findAllById(ids);

        if (members.size() != ids.stream().distinct().count()) {
            Set<Long> foundIds = members.stream()
                    .map(Member::getId)
                    .collect(Collectors.toSet());

            List<Long> missingIds = ids.stream()
                    .distinct()
                    .filter(id -> !foundIds.contains(id))
                    .toList();

            log.warn("Some member ids were not found during batch lookup: missingIds={}", missingIds);
        }

        return members.stream()
                .map(this::toMemberResponse)
                .toList();
    }

    public List<MemberManagementResponse> findManagedMembers(String keyword, boolean deleted, String status) {
        MemberStatus memberStatus = deleted ? MemberStatus.DELETED : MemberStatus.from(status);
        List<Member> members = memberRepository.searchManagedMembers(memberStatus, MemberStatus.ACTIVE, keyword);
        Map<Long, String> deleteReasonMap = deleted ? findLatestDeleteReasonMap(members) : Map.of();

        return members.stream()
                .map(member -> toMemberManagementResponse(member, deleteReasonMap.get(member.getId())))
                .toList();
    }

    @Transactional
    public MemberManagementResponse updateRole(Long id, MemberRoleUpdateRequest request, Long currentMemberId) {
        if (id.equals(currentMemberId)) {
            throw new IllegalArgumentException("본인의 권한은 변경할 수 없습니다.");
        }

        Role role;
        try {
            role = Role.valueOf(request.role().toUpperCase());
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("지원하지 않는 권한입니다.");
        }

        Member member = memberRepository.findByIdAndNotDeleted(id, MemberStatus.DELETED)
                .orElseThrow(() -> new IllegalArgumentException("회원이 존재하지 않습니다."));

        member.updateRole(role);
        log.info("Member role updated: memberId={}, role={}", member.getId(), member.getRole());
        return toMemberManagementResponse(member);
    }

    @Transactional
    public void deleteMember(Long id, MemberDeleteRequest request, Long currentMemberId) {
        if (id.equals(currentMemberId)) {
            throw new IllegalArgumentException("본인 계정은 삭제할 수 없습니다.");
        }

        Member member = memberRepository.findByIdAndNotDeleted(id, MemberStatus.DELETED)
                .orElseThrow(() -> new IllegalArgumentException("회원이 존재하지 않습니다."));

        String reason = normalizeDeleteReason(request);
        refreshTokenRepository.delete(member.getId());
        member.softDelete();
        saveStatusHistory(member, MemberStatusAction.DELETE, reason, currentMemberId);
        log.info("Member soft deleted: memberId={}, loginId={}", member.getId(), member.getLoginId());
    }

    @Transactional
    public MemberManagementResponse restoreMember(Long id, MemberRestoreRequest request, Long currentMemberId) {
        Member member = memberRepository.findByIdAndStatus(id, MemberStatus.DELETED)
                .orElseThrow(() -> new IllegalArgumentException("삭제된 회원이 존재하지 않습니다."));

        String reason = normalizeOptionalReason(request == null ? null : request.reason(), "복구 사유");
        member.restore();
        saveStatusHistory(member, MemberStatusAction.RESTORE, reason, currentMemberId);
        log.info("Member restored: memberId={}, loginId={}", member.getId(), member.getLoginId());
        return toMemberManagementResponse(member);
    }

    @Transactional
    public MemberManagementResponse updateSuspension(
            Long id,
            MemberSuspensionRequest request,
            Long currentMemberId
    ) {
        if (id.equals(currentMemberId)) {
            throw new IllegalArgumentException("본인 계정은 일시정지할 수 없습니다.");
        }

        Member member = memberRepository.findByIdAndNotDeleted(id, MemberStatus.DELETED)
                .orElseThrow(() -> new IllegalArgumentException("회원이 존재하지 않습니다."));

        String reason = normalizeSuspensionReason(request);
        member.updateSuspended(request.suspended(), reason);
        saveStatusHistory(
                member,
                request.suspended() ? MemberStatusAction.SUSPEND : MemberStatusAction.RELEASE,
                reason,
                currentMemberId
        );

        if (request.suspended()) {
            refreshTokenRepository.delete(member.getId());
        }

        log.info("Member suspension updated: memberId={}, suspended={}", member.getId(), member.isSuspended());
        return toMemberManagementResponse(member);
    }

    public List<MemberStatusHistoryResponse> findStatusHistories(Long memberId) {
        List<MemberStatusHistory> histories = memberStatusHistoryRepository.findByMemberIdOrderByCreatedAtDesc(memberId);
        Map<Long, String> actorNameMap = findActorNameMap(histories);

        return histories.stream()
                .map(history -> toMemberStatusHistoryResponse(history, actorNameMap))
                .toList();
    }

    private Map<Long, String> findActorNameMap(List<MemberStatusHistory> histories) {
        List<Long> actorIds = histories.stream()
                .map(MemberStatusHistory::getActorMemberId)
                .distinct()
                .toList();

        return memberRepository.findAllById(actorIds).stream()
                .collect(Collectors.toMap(Member::getId, Member::getName));
    }

    private Map<Long, String> findLatestDeleteReasonMap(List<Member> members) {
        List<Long> memberIds = members.stream()
                .map(Member::getId)
                .toList();

        if (memberIds.isEmpty()) {
            return Map.of();
        }

        Map<Long, String> reasonMap = new java.util.HashMap<>();
        memberStatusHistoryRepository.findByMemberIdsAndActionOrderByCreatedAtDesc(
                        memberIds,
                        MemberStatusAction.DELETE
                )
                .forEach(history -> reasonMap.putIfAbsent(history.getMember().getId(), history.getReason()));

        return reasonMap;
    }

    private void saveStatusHistory(
            Member member,
            MemberStatusAction action,
            String reason,
            Long actorMemberId
    ) {
        memberStatusHistoryRepository.save(new MemberStatusHistory(member, action, reason, actorMemberId));
    }

    private String normalizeSuspensionReason(MemberSuspensionRequest request) {
        String reason = request.reason() == null ? "" : request.reason().trim();
        if (!request.suspended()) {
            return normalizeOptionalReason(reason, "정지 해제 사유");
        }

        if (reason.isBlank()) {
            throw new IllegalArgumentException("일시정지 사유를 입력해 주세요.");
        }

        if (reason.length() > 500) {
            throw new IllegalArgumentException("일시정지 사유는 500자 이하로 입력해 주세요.");
        }

        return reason;
    }

    private String normalizeDeleteReason(MemberDeleteRequest request) {
        return normalizeOptionalReason(request == null ? null : request.reason(), "삭제 사유");
    }

    private String normalizeOptionalReason(String value, String fieldName) {
        String reason = value == null ? "" : value.trim();
        if (reason.isBlank()) {
            return null;
        }

        if (reason.length() > 500) {
            throw new IllegalArgumentException(fieldName + "는 500자 이하로 입력해 주세요.");
        }

        return reason;
    }

    private MemberResponse toMemberResponse(Member member) {
        return new MemberResponse(
                member.getId(),
                member.getLoginId(),
                member.getName(),
                member.getEmail(),
                member.getRole().name()
        );
    }

    private MemberStatusHistoryResponse toMemberStatusHistoryResponse(
            MemberStatusHistory history,
            Map<Long, String> actorNameMap
    ) {
        return new MemberStatusHistoryResponse(
                history.getId(),
                history.getMember().getId(),
                history.getAction().name(),
                history.getReason(),
                history.getActorMemberId(),
                actorNameMap.getOrDefault(history.getActorMemberId(), "알 수 없는 처리자"),
                history.getCreatedAt()
        );
    }

    private MemberManagementResponse toMemberManagementResponse(Member member) {
        return toMemberManagementResponse(member, null);
    }

    private MemberManagementResponse toMemberManagementResponse(Member member, String deleteReason) {
        return new MemberManagementResponse(
                member.getId(),
                member.getLoginId(),
                member.getName(),
                member.getEmail(),
                member.getRole().name(),
                member.getStatus().name(),
                member.isSuspended(),
                member.getCreatedAt(),
                member.getSuspendedAt(),
                member.getSuspensionReason(),
                member.getDeletedAt(),
                deleteReason,
                member.getUpdatedAt()
        );
    }
}
