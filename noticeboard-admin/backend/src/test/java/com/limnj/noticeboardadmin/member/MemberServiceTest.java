package com.limnj.noticeboardadmin.member;

import com.limnj.noticeboardadmin.exception.BizException;
import com.warrenstrange.googleauth.GoogleAuthenticator;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static com.limnj.noticeboardadmin.exception.ErrorCode.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
class MemberServiceTest {

    @Autowired MemberService memberServiceImpl;
    @Autowired MemberMapper memberMapper;

    @Test
    @DisplayName("관리자로 회원 가입을 한다.")
    void saveAdminMember_success() {
        AdminMemberRequestDto requestDto = MemberFixture.createMemberRequest();

        memberServiceImpl.saveAdminMember(requestDto);

        AdminMemberResponseDto findMember = memberMapper.findMemberById(requestDto.getId()).orElseThrow();
        Assertions.assertThat(findMember.getUsername()).isEqualTo(requestDto.getUsername());
        Assertions.assertThat(findMember.getEmail()).isEqualTo(requestDto.getEmail());
        Assertions.assertThat(findMember.getPassword()).isEqualTo(requestDto.getPassword());
        Assertions.assertThat(findMember.getRole()).isEqualTo(Role.ROLE_USER.toString());
    }

    @Test
    @DisplayName("회원 PK 로 회원을 단일 조회한다")
    public void findMemberById_success(){
        AdminMemberRequestDto requestDto = MemberFixture.createMemberRequest();
        memberServiceImpl.saveAdminMember(requestDto);

        AdminMemberResponseDto findMember = memberServiceImpl.findMemberById(requestDto.getId());

        Assertions.assertThat(findMember.getUsername()).isEqualTo(requestDto.getUsername());
        Assertions.assertThat(findMember.getEmail()).isEqualTo(requestDto.getEmail());
        Assertions.assertThat(findMember.getPassword()).isEqualTo(requestDto.getPassword());
        Assertions.assertThat(findMember.getRole()).isEqualTo(Role.ROLE_USER.toString()); // default
    }

    @Test
    @DisplayName("존재하지 않는 회원 PK 로 회원을 조회할 경우 예외가 발생한다.")
    public void findMemberById_failure(){
        Long memberId = 1L;

        assertThatThrownBy(() -> memberServiceImpl.findMemberById(memberId))
                .isInstanceOf(BizException.class)
                .hasMessage("존재하지 않는 회원");
    }

    @Test
    @DisplayName("관리자 회원 로그인에 성공한다.")
    public void loginWithCredentials_success(){
        AdminMemberRequestDto requestDto = MemberFixture.createMemberRequest();
        memberServiceImpl.saveAdminMember(requestDto);

        LoginRequestDto loginDto = MemberFixture.createLoginRequest();

        LoginResponseDto loginResponseDto = memberServiceImpl.loginWithCredentials(loginDto);

        Assertions.assertThat(loginResponseDto.getUsername()).isEqualTo(requestDto.getUsername());
        Assertions.assertThat(loginResponseDto.getEmail()).isEqualTo(requestDto.getEmail());
    }

    @Test
    @DisplayName("관리자 회원의 비밀번호가 잘못된 경우 예외가 발생한다.")
    public void loginWithCredentials_failure(){
        AdminMemberRequestDto requestDto = MemberFixture.createMemberRequest();
        memberServiceImpl.saveAdminMember(requestDto);

        LoginRequestDto loginDto = MemberFixture.createLoginRequestWithPassword("wrong-password");

        assertThatThrownBy(() -> memberServiceImpl.loginWithCredentials(loginDto))
                .isInstanceOf(BizException.class)
                .hasMessage(PASSWORD_MISMATCH.getDescription());
    }

    @Test
    @DisplayName("관리자 2FA QR 코드 생성 시 secretKey 를 저장한다")
    public void updateSecretKeyByUsername_success(){
        AdminMemberRequestDto requestDto = MemberFixture.createMemberRequest();
        GoogleAuthenticator gAuth = new GoogleAuthenticator();
        String secretKey = gAuth.createCredentials().getKey();
        memberServiceImpl.saveAdminMember(requestDto);

        memberServiceImpl.updateSecretKeyByUsername(requestDto.getUsername(), secretKey);

        String findSecretKey = memberMapper.findSecretKeyByEmail(requestDto.getEmail()).orElseThrow();
        Assertions.assertThat(findSecretKey).isEqualTo(secretKey);
    }


    @Test
    @DisplayName("존재하지 않는 회원의 QR 등록을 거절한다")
    public void updateSecretKeyByUsername_failure(){
        String username = "missing-user";
        GoogleAuthenticator gAuth = new GoogleAuthenticator();
        String secretKey = gAuth.createCredentials().getKey();

        assertThatThrownBy(() -> memberServiceImpl.updateSecretKeyByUsername(username, secretKey))
                .isInstanceOf(BizException.class)
                .hasMessage(MEMBER_NOT_FOUND.getDescription());
    }

    @Test
    @DisplayName("회원 이메일로 저장되어있는 2FA QR secretKey 를 조회한다")
    public void findSecretKeyByEmail_success(){
        AdminMemberRequestDto requestDto = MemberFixture.createMemberRequest();
        GoogleAuthenticator gAuth = new GoogleAuthenticator();
        String secretKey = gAuth.createCredentials().getKey();
        memberServiceImpl.saveAdminMember(requestDto);
        memberServiceImpl.updateSecretKeyByUsername(requestDto.getUsername(), secretKey);

        String secretKeyByEmail = memberServiceImpl.findSecretKeyByEmail(requestDto.getEmail());

        Assertions.assertThat(secretKeyByEmail).isEqualTo(secretKey);
    }

    @Test
    @DisplayName("QR 을 생성하지 않은 회원이 QR 검증을 요청하면 예외가 발생한다")
    public void findSecretKeyByEmail_failure(){
        AdminMemberRequestDto requestDto = MemberFixture.createMemberRequest();
        memberServiceImpl.saveAdminMember(requestDto);

        assertThatThrownBy(() -> memberServiceImpl.findSecretKeyByEmail(requestDto.getEmail()))
                .isInstanceOf(BizException.class)
                .hasMessage(QR_NOT_GENERATE.getDescription());
    }

    @Test
    @DisplayName("로그인 실패 시 해당 계정의 로그인 실패 횟수가 증가한다")
    public void increaseLoginFailureCount_success(){
        AdminMemberRequestDto requestDto = MemberFixture.createMemberRequest();
        memberServiceImpl.saveAdminMember(requestDto);
        LoginRequestDto loginRequestDto = MemberFixture.createLoginRequest(requestDto);

        for (int i = 0; i < 4; i++) {
            assertThatThrownBy(() -> memberServiceImpl.loginWithCredentials(loginRequestDto))
                    .isInstanceOf(BizException.class);
        }

        AdminMemberResponseDto member = memberMapper.findMemberByUsername(requestDto.getUsername()).orElseThrow();
        assertThat(member.getLoginFailCount()).isEqualTo(4);
    }

    @Test
    @DisplayName("로그인 5회 실패 시 해당 계정이 5분간 잠긴다")
    public void accountLockWhenLoginWithCredentials(){
        AdminMemberRequestDto requestDto = MemberFixture.createMemberRequest();
        memberServiceImpl.saveAdminMember(requestDto);
        LoginRequestDto loginRequestDto = MemberFixture.createLoginRequest(requestDto);

        for (int i = 0; i < 4; i++) {
            assertThatThrownBy(() -> memberServiceImpl.loginWithCredentials(loginRequestDto))
                    .isInstanceOf(BizException.class);
        }

        assertThatThrownBy(() -> memberServiceImpl.loginWithCredentials(loginRequestDto))
                .isInstanceOf(BizException.class)
                .hasMessage(ACCOUNT_LOCKED.getDescription());
    }
}
