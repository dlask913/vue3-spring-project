package com.example.noticeboardservice.dto;

import com.example.noticeboardservice.dto.notice.NoticeRequestDto;
import com.example.noticeboardservice.dto.notice.PostType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NoticeRequestDtoTest {

    @Test
    @DisplayName("JSON 요청에 postType 이 없으면 게시글로 저장한다.")
    void defaultPostType() throws Exception {
        NoticeRequestDto dto = new ObjectMapper().readValue(
                "{\"title\":\"제목\",\"content\":\"내용\",\"memberId\":1}", NoticeRequestDto.class);

        assertThat(dto.getPostType()).isEqualTo(PostType.POST);
    }
}
