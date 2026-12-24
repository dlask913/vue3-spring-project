package com.example.noticeboardservice.dto.product;

import com.example.noticeboardservice.dto.notice.PostType;

public record ProductResponseDto (
        Long id,
        String title,
        String content,
        String category,
        Integer standardPrice,
        String imgUrl,
        Long ownerId,
        String postDate,
        String deadline,
        PostType postType
){
    public ProductResponseDto(Long id, String title, String content, String category, Integer standardPrice, String imgUrl, Long ownerId, String postDate, String deadline) {
        this(id, title, content, category, standardPrice, imgUrl, ownerId, postDate, deadline, PostType.PRODUCT);
    }

    public ProductResponseDto(Long id, String title, String content, String category, Integer standardPrice, String imgUrl, Long ownerId, String postDate) {
        this(id, title, content, category, standardPrice, imgUrl, ownerId, postDate, null);
    }
}
