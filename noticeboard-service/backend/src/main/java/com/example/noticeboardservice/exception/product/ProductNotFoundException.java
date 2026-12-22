package com.example.noticeboardservice.exception.product;

import com.example.noticeboardservice.exception.common.BizException;

public class ProductNotFoundException extends BizException {
    @Override
    public int getStatus() {
        return 404;
    }

    @Override
    public String getMessage() {
        return "존재하지 않는 상품입니다.";
    }
}
