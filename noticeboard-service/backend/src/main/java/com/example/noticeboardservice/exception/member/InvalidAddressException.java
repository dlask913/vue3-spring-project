package com.example.noticeboardservice.exception.member;

import com.example.noticeboardservice.exception.common.BizException;

public class InvalidAddressException extends BizException {
    @Override
    public int getStatus() {
        return 400;
    }

    @Override
    public String getMessage() {
        return "주소를 입력한 경우 위도(-90~90)와 경도(-180~180)를 올바르게 입력해야 합니다.";
    }
}
