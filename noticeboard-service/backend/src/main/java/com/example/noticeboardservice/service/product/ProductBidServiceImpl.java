package com.example.noticeboardservice.service.product;

import com.example.noticeboardservice.dto.product.ProductBidDto;
import com.example.noticeboardservice.exception.product.BidPriceBelowCurrentException;
import com.example.noticeboardservice.exception.product.ProductNotFoundException;
import com.example.noticeboardservice.mapper.product.ProductBidHistoryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

@Service @Transactional
@RequiredArgsConstructor
public class ProductBidServiceImpl implements ProductBidService{
    private final ProductBidHistoryMapper productBidHistoryMapper;

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public int addBidHistory(ProductBidDto productBidDto) {
        // 같은 상품의 선행 입찰이 커밋된 뒤, 별도 SELECT로 최신 가격을 읽는다.
        Integer standardPrice = productBidHistoryMapper.lockProductAndFindStandardPrice(productBidDto.getProductId());
        if (standardPrice == null) {
            throw new ProductNotFoundException();
        }
        ProductBidDto latestBid = productBidHistoryMapper.findLatestBidHistory(productBidDto.getProductId());
        int currentPrice = latestBid == null ? standardPrice : latestBid.getBidPrice();
        if (productBidDto.getBidPrice() <= currentPrice) {
            throw new BidPriceBelowCurrentException();
        }
        return productBidHistoryMapper.addBidHistory(productBidDto);
    }

    @Override
    public ProductBidDto findLatestBidHistory(Long productId) {
        return productBidHistoryMapper.findLatestBidHistory(productId);
    }

}
