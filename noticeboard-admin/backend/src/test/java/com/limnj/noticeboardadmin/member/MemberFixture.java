package com.limnj.noticeboardadmin.member;


import org.springframework.security.crypto.password.PasswordEncoder;

public class MemberFixture {
    private static final String USERNAME = "limnj";
    private static final String EMAIL = "limnj@test.com";
    private static final String PASSWORD = "secret-password";

    public static AdminMemberRequestDto createMemberRequest(String username, String email, String password) {
        return AdminMemberRequestDto.builder()
                .email(email)
                .username(username)
                .password(password)
                .build();
    }

    public static AdminMemberRequestDto createMemberRequest() {
        return createMemberRequest(USERNAME, EMAIL, PASSWORD);
    }

    public static LoginRequestDto createLoginRequest(AdminMemberRequestDto memberRequest) {
        return new LoginRequestDto(memberRequest.getUsername(), memberRequest.getEmail(), memberRequest.getPassword(), "", "");
    }

    public static LoginRequestDto createLoginRequestWithPassword(String password) {
        return new LoginRequestDto(USERNAME, EMAIL, password, "", "");
    }

    public static LoginRequestDto createLoginRequest() {
        return new LoginRequestDto(USERNAME, EMAIL, PASSWORD, "", "");
    }
}
