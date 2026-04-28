package com.demo.memberservice.dto;


import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
@AllArgsConstructor
public class MemberResponse {

    private Long id;
    private String loginId;
    private String name;
    private String email;
    private String role;

}



