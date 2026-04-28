package com.demo.boardservice.client;

import com.demo.boardservice.dto.MemberClientResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

//@FeignClient(name = "member-service", url = "http://localhost:8081") 유레카 세팅전
@FeignClient(name = "member-service", fallback = MemberClientFallback.class)
public interface MemberClient {

    @GetMapping("/members/{id}")
    MemberClientResponse getMember(@PathVariable Long id);

    @GetMapping("/members")
    List<MemberClientResponse> getMembers(@RequestParam("ids") List<Long> ids);
}
