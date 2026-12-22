package com.example.noticeboardservice.mapper.product;

import com.example.noticeboardservice.dto.product.ProductBidDto;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface ProductBidHistoryMapper {
    Integer lockProductAndFindStandardPrice(Long productId);
    int addBidHistory(ProductBidDto productBidDto);
    ProductBidDto findLatestBidHistory(Long productId);
    void deleteAll();
    List<ProductBidDto> findAllBidHistories();
}
