package com.demo.boardservice.client;

import com.demo.boardservice.dto.MemberClientResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class MemberClientFallback implements MemberClient {

    @Override
    public MemberClientResponse getMember(Long id) {
        log.warn("Member service fallback used for single member lookup: memberId={}", id);
        return fallbackMember(id);
    }

    @Override
    public List<MemberClientResponse> getMembers(List<Long> ids) {
        log.warn("Member service fallback used for batch member lookup: memberIds={}", ids);
        return ids.stream()
                .distinct()
                .map(this::fallbackMember)
                .toList();
    }

    private MemberClientResponse fallbackMember(Long id) {
        return new MemberClientResponse(id, "", "알 수 없는 작성자", "");
    }
}
