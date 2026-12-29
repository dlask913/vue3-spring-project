package com.example.noticeboardservice.controller;

import com.example.noticeboardservice.controller.member.MemberController;
import com.example.noticeboardservice.dto.member.AddressRequestDto;
import com.example.noticeboardservice.dto.member.MemberRequestDto;
import com.example.noticeboardservice.dto.member.MemberResponseDto;
import com.example.noticeboardservice.exception.common.GlobalExceptionController;
import com.example.noticeboardservice.mapper.member.AddressMapper;
import com.example.noticeboardservice.mapper.member.MemberMapper;
import com.example.noticeboardservice.service.file.FileInfoService;
import com.example.noticeboardservice.service.member.AddressServiceImpl;
import com.example.noticeboardservice.service.member.MemberServiceImpl;
import com.example.noticeboardservice.service.util.RecaptchaService;
import com.example.noticeboardservice.utils.JwtTokenUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("회원가입 선택 주소 검증: 실제 컨트롤러·서비스, DB 매퍼 mock")
class MemberRegistrationTest {
    private MemberMapper memberMapper;
    private AddressMapper addressMapper;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        memberMapper = mock(MemberMapper.class);
        addressMapper = mock(AddressMapper.class);
        MemberServiceImpl memberService = new MemberServiceImpl(memberMapper,
                mock(JwtTokenUtil.class), mock(FileInfoService.class), new AddressServiceImpl(addressMapper));
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new MemberController(memberService, mock(RecaptchaService.class)))
                .setControllerAdvice(new GlobalExceptionController())
                .setMessageConverters(new StringHttpMessageConverter(StandardCharsets.UTF_8),
                        new MappingJackson2HttpMessageConverter())
                .build();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            ",\"address\":null",
            ",\"address\":{}",
            ",\"address\":{\"addressName\":\"  \",\"roadAddressName\":\"\",\"latitude\":null,\"longitude\":null}"
    })
    @DisplayName("주소가 없거나 빈 객체이면 회원만 저장하고 가입에 성공한다")
    void registersWithoutAddress(String addressFragment) throws Exception {
        stubMemberInsert();

        mockMvc.perform(post("/member").contentType(MediaType.APPLICATION_JSON)
                        .content(request(addressFragment)))
                .andExpect(status().isOk())
                .andExpect(content().string("회원 가입이 완료되었습니다."));

        verify(memberMapper).insertMember(any(MemberRequestDto.class));
        verifyNoInteractions(addressMapper);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"addressName\":\"테스트 주소\"}",
            "{\"roadAddressName\":\"테스트 도로명\"}",
            "{\"latitude\":37.5}",
            "{\"longitude\":127.0}",
            "{\"latitude\":-90.00000001,\"longitude\":127}",
            "{\"latitude\":90.00000001,\"longitude\":127}",
            "{\"latitude\":37.5,\"longitude\":-180.00000001}",
            "{\"latitude\":37.5,\"longitude\":180.00000001}"
    })
    @DisplayName("주소의 좌표가 누락되거나 범위를 벗어나면 400을 반환하고 아무것도 저장하지 않는다")
    void rejectsInvalidCoordinatesBeforeSaving(String addressJson) throws Exception {
        mockMvc.perform(post("/member").contentType(MediaType.APPLICATION_JSON)
                        .content(request(",\"address\":" + addressJson)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(
                        "주소를 입력한 경우 위도(-90~90)와 경도(-180~180)를 올바르게 입력해야 합니다."));

        verify(memberMapper, never()).insertMember(any());
        verifyNoInteractions(addressMapper);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"addressName\":\"테스트 주소\",\"latitude\":37.5,\"longitude\":127}",
            "{\"latitude\":\"37.5\",\"longitude\":\"127.0\"}",
            "{\"latitude\":0,\"longitude\":0}",
            "{\"latitude\":-90,\"longitude\":-180}",
            "{\"latitude\":90,\"longitude\":180}"
    })
    @DisplayName("유효한 좌표는 숫자 문자열·0·경계값도 허용하고 생성된 회원 ID로 주소를 저장한다")
    void savesValidAddressForCreatedMember(String addressJson) throws Exception {
        stubMemberInsert();
        when(addressMapper.insertAddress(any())).thenReturn(1);

        mockMvc.perform(post("/member").contentType(MediaType.APPLICATION_JSON)
                        .content(request(",\"address\":" + addressJson)))
                .andExpect(status().isOk());

        ArgumentCaptor<AddressRequestDto> addressCaptor = ArgumentCaptor.forClass(AddressRequestDto.class);
        var order = inOrder(memberMapper, addressMapper);
        order.verify(memberMapper).insertMember(any(MemberRequestDto.class));
        order.verify(addressMapper).insertAddress(addressCaptor.capture());
        assertThat(addressCaptor.getValue().getMemberId()).isEqualTo(42L);
        assertThat(addressCaptor.getValue().getLatitude()).isNotNull();
        assertThat(addressCaptor.getValue().getLongitude()).isNotNull();
    }

    @Test
    @DisplayName("숫자가 아닌 좌표는 요청 변환 단계에서 400으로 거절한다")
    void rejectsNonNumericCoordinates() throws Exception {
        mockMvc.perform(post("/member").contentType(MediaType.APPLICATION_JSON)
                        .content(request(",\"address\":{\"latitude\":\"invalid\",\"longitude\":127}")))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(memberMapper, addressMapper);
    }

    @Test
    @DisplayName("주소 없는 가입도 기존 이메일 중복 검증을 유지한다")
    void rejectsDuplicateEmailWithoutAddress() throws Exception {
        when(memberMapper.findMemberByEmail("member@example.test")).thenReturn(
                new MemberResponseDto(1L, "기존 회원", "member@example.test", "password", null, null));

        mockMvc.perform(post("/member").contentType(MediaType.APPLICATION_JSON).content(request("")))
                .andExpect(status().isBadRequest());

        verify(memberMapper, never()).insertMember(any());
        verifyNoInteractions(addressMapper);
    }

    private void stubMemberInsert() {
        when(memberMapper.insertMember(any())).thenAnswer(invocation -> {
            MemberRequestDto member = invocation.getArgument(0);
            ReflectionTestUtils.setField(member, "id", 42L);
            return 1;
        });
    }

    private String request(String addressFragment) {
        return "{\"email\":\"member@example.test\",\"username\":\"테스트 회원\","
                + "\"password\":\"test-password\"" + addressFragment + "}";
    }
}
