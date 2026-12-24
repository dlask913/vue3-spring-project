package com.example.noticeboardservice.mapper;

import com.example.noticeboardservice.dto.member.MemberRequestDto;
import com.example.noticeboardservice.dto.product.ProductBidDto;
import com.example.noticeboardservice.dto.product.ProductRequestDto;
import com.example.noticeboardservice.dto.product.ProductResponseDto;
import com.example.noticeboardservice.mapper.member.MemberMapper;
import com.example.noticeboardservice.mapper.product.ProductBidHistoryMapper;
import com.example.noticeboardservice.mapper.product.ProductMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@MybatisTest(properties = "spring.datasource.url=jdbc:tc:postgresql:17:///mapperboard")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ProductListMapperTest {
    @Autowired
    private MemberMapper memberMapper;
    @Autowired
    private ProductMapper productMapper;
    @Autowired
    private ProductBidHistoryMapper productBidHistoryMapper;

    private Long ownerId;

    @BeforeEach
    void insertProductWithBid() {
        MemberRequestDto owner = MemberRequestDto.builder()
                .username("owner").email("owner@example.test").password("test-password").build();
        memberMapper.insertMember(owner);
        ownerId = owner.getId();
        ProductRequestDto product = ProductRequestDto.builder()
                .title("Desk").content("Content").category("FURNITURE")
                .standardPrice(10000).ownerId(ownerId).deadline("2030-12-31").build();
        productMapper.insertProduct(product);
        productBidHistoryMapper.addBidHistory(ProductBidDto.builder()
                .productId(product.getId()).customerId(ownerId).bidPrice(12000).build());
    }

    @Test
    @DisplayName("모든 상품 목록 조회는 마감일을 함께 내려준다")
    void returnsDeadlineInEveryProductList() {
        for (List<ProductResponseDto> products : List.of(
                productMapper.findAllProducts(),
                productMapper.searchProductsByKeyword("post_date", "desc", Map.of("title", "Desk")),
                productMapper.findProductsByCategory("FURNITURE"),
                productMapper.findProductsByMemberId(ownerId))) {
            assertThat(products).extracting(ProductResponseDto::deadline).containsExactly("2030-12-31");
        }
    }

    @Test
    @DisplayName("카테고리별 조회는 키워드 검색과 같은 현재가를 내려준다")
    void returnsCurrentPriceByCategory() {
        assertThat(productMapper.findProductsByCategory("FURNITURE"))
                .extracting(ProductResponseDto::standardPrice).containsExactly(12000);
    }
}
