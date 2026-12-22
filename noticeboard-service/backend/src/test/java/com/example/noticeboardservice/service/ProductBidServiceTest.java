package com.example.noticeboardservice.service;

import com.example.noticeboardservice.dto.product.ProductBidDto;
import com.example.noticeboardservice.controller.product.ProductBidController;
import com.example.noticeboardservice.exception.common.GlobalExceptionController;
import com.example.noticeboardservice.exception.product.BidPriceBelowCurrentException;
import com.example.noticeboardservice.exception.product.ProductNotFoundException;
import com.example.noticeboardservice.mapper.product.ProductBidHistoryMapper;
import com.example.noticeboardservice.service.product.ProductBidService;
import com.example.noticeboardservice.service.product.ProductBidServiceImpl;
import org.apache.ibatis.datasource.unpooled.UnpooledDataSource;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.mapper.MapperFactoryBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.AbstractDataSource;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 실제 PostgreSQL, MyBatis, Spring 트랜잭션 프록시로 검증한다.
 * 준비 데이터를 커밋하여 작업 스레드에서도 읽게 하고 전용 스키마로 격리한다.
 * 테스트 종료 시 전용 스키마만 삭제한다. Docker와 외부 메일 서버는 사용하지 않는다.
 */
@SpringJUnitConfig(classes = ProductBidServiceTest.TestConfig.class,
        initializers = ConfigDataApplicationContextInitializer.class)
@TestPropertySource(properties = {
        "spring.config.import=optional:file:${LOCAL_SECRETS_FILE:../.env.local}[.properties]",
        "spring.datasource.url=jdbc:postgresql://${POSTGRES_HOST:localhost}:${POSTGRES_PORT:5432}/${POSTGRES_TEST_DB:${POSTGRES_DB:noticeboard}}",
        "spring.datasource.username=${POSTGRES_USER}",
        "spring.datasource.password=${POSTGRES_PASSWORD}"
})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@DisplayName("상품별 입찰 동시성 PostgreSQL 통합 테스트")
class ProductBidServiceTest {
    @Autowired @Qualifier("firstBidService") ProductBidService first;
    @Autowired @Qualifier("secondBidService") ProductBidService second;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager transactionManager;
    private ExecutorService workers;
    private Long buyerId;
    private Long productId;

    @BeforeEach
    void setUp() {
        workers = Executors.newFixedThreadPool(12);
        buyerId = jdbc.queryForObject("INSERT INTO members(email) VALUES (?) RETURNING id",
                Long.class, UUID.randomUUID() + "@bid.test");
        productId = newProduct();
    }

    @AfterEach
    void stopWorkers() throws InterruptedException {
        workers.shutdownNow();
        assertThat(workers.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
    }

    @Test
    @DisplayName("이력이 없는 상품은 시작 가격으로 검증하고 이후 최고 입찰과 회원 정보를 조회한다")
    void savesBidsAndFindsHighestBid() {
        first.addBidHistory(bid(productId, 1100));
        second.addBidHistory(bid(productId, 1200));
        assertThat(prices(productId)).containsExactly(1100, 1200);
        ProductBidDto latest = first.findLatestBidHistory(productId);
        assertThat(latest.getBidPrice()).isEqualTo(1200);
        assertThat(latest.getCustomerId()).isEqualTo(buyerId);
    }

    @ParameterizedTest
    @ValueSource(ints = {900, 1000})
    @DisplayName("시작 가격 이하의 첫 입찰을 거절하고 이력을 남기지 않는다")
    void rejectsPriceAtOrBelowStartingPrice(int price) {
        assertThatThrownBy(() -> first.addBidHistory(bid(productId, price)))
                .isInstanceOf(BidPriceBelowCurrentException.class);
        assertThat(prices(productId)).isEmpty();
    }

    @Test
    @DisplayName("기존 최고가와 같거나 낮은 입찰을 거절한다")
    void rejectsPriceAtOrBelowCurrentBid() {
        first.addBidHistory(bid(productId, 1200));
        for (int price : new int[]{1100, 1200}) {
            assertThatThrownBy(() -> second.addBidHistory(bid(productId, price)))
                    .isInstanceOf(BidPriceBelowCurrentException.class);
        }
        assertThat(prices(productId)).containsExactly(1200);
    }

    @Test
    @DisplayName("존재하지 않는 상품은 명시적인 상품 조회 오류로 거절한다")
    void rejectsMissingProduct() throws Exception {
        assertThatThrownBy(() -> first.addBidHistory(bid(Long.MAX_VALUE, 1200)))
                .isInstanceOf(ProductNotFoundException.class);
        MockMvcBuilders.standaloneSetup(new ProductBidController(first))
                .setControllerAdvice(new GlobalExceptionController())
                .build()
                .perform(post("/bid")
                        .contentType("application/json")
                        .content("{\"productId\":9223372036854775807,\"bidPrice\":1200}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("서로 다른 서비스 인스턴스의 같은 가격 동시 입찰은 한 건만 저장한다")
    void acceptsOnlyOneOfEqualConcurrentBids() throws Exception {
        List<Boolean> results = concurrentBids(Collections.nCopies(12, 1100));
        assertThat(results.stream().filter(Boolean::booleanValue).count()).isEqualTo(1);
        assertThat(prices(productId)).containsExactly(1100);
    }

    @Test
    @DisplayName("다른 가격의 동시 입찰은 저장 순서대로 증가하며 최종 최고가를 보존한다")
    void savesOnlyIncreasingBids() throws Exception {
        List<Boolean> results = concurrentBids(List.of(1500, 1100, 1900, 1300, 2200, 1200,
                1800, 1400, 2100, 1600, 2000, 1700));
        List<Integer> saved = prices(productId);
        assertThat(saved).isSortedAccordingTo(Integer::compareTo).doesNotHaveDuplicates();
        assertThat(saved.get(saved.size() - 1)).isEqualTo(2200);
        assertThat(results.stream().filter(Boolean::booleanValue).count()).isEqualTo(saved.size());
    }

    @Test
    @DisplayName("높은 입찰 커밋을 기다린 낮은 입찰은 거절하고 다른 상품은 기다리지 않는다")
    void waitsForCommitAndRechecksPrice() throws Exception {
        CountDownLatch highInserted = new CountDownLatch(1);
        CountDownLatch allowCommit = new CountDownLatch(1);
        CountDownLatch lowStarted = new CountDownLatch(1);
        AtomicInteger lowPid = new AtomicInteger();
        Long otherProduct = newProduct();
        Future<?> high = workers.submit(() -> transaction().executeWithoutResult(status -> {
            first.addBidHistory(bid(productId, 1200));
            highInserted.countDown();
            await(allowCommit);
        }));
        Future<Boolean> low;
        try {
            await(highInserted);
            low = workers.submit(() -> transaction().execute(status -> {
                lowPid.set(jdbc.queryForObject("SELECT pg_backend_pid()", Integer.class));
                lowStarted.countDown();
                second.addBidHistory(bid(productId, 1100));
                return true;
            }));
            await(lowStarted);
            assertBlockedInDatabase(lowPid.get());
            assertThat(workers.submit(() -> second.addBidHistory(bid(otherProduct, 1100)))
                    .get(5, TimeUnit.SECONDS)).isEqualTo(1);
        } finally {
            allowCommit.countDown();
        }
        high.get(10, TimeUnit.SECONDS);
        assertThatThrownBy(() -> low.get(10, TimeUnit.SECONDS))
                .isInstanceOf(ExecutionException.class)
                .hasCauseInstanceOf(BidPriceBelowCurrentException.class);
        assertThat(prices(productId)).containsExactly(1200);
    }

    @Test
    @DisplayName("입찰 롤백 시 이력과 잠금이 해제되어 다음 입찰을 허용한다")
    void releasesLockAfterRollback() throws Exception {
        assertThatThrownBy(() -> transaction().executeWithoutResult(status -> {
            first.addBidHistory(bid(productId, 1200));
            throw new IllegalStateException("테스트 롤백");
        })).isInstanceOf(IllegalStateException.class);
        assertThat(workers.submit(() -> second.addBidHistory(bid(productId, 1100)))
                .get(5, TimeUnit.SECONDS)).isEqualTo(1);
        assertThat(prices(productId)).containsExactly(1100);
    }

    private List<Boolean> concurrentBids(List<Integer> prices) throws Exception {
        CountDownLatch ready = new CountDownLatch(prices.size());
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> futures = new ArrayList<>();
        for (int i = 0; i < prices.size(); i++) {
            ProductBidService service = i % 2 == 0 ? first : second;
            int price = prices.get(i);
            futures.add(workers.submit(() -> {
                ready.countDown();
                await(start);
                try {
                    service.addBidHistory(bid(productId, price));
                    return true;
                } catch (BidPriceBelowCurrentException expected) {
                    return false;
                }
            }));
        }
        try { await(ready); } finally { start.countDown(); }
        List<Boolean> results = new ArrayList<>();
        // 예상한 가격 거절 외의 스레드 오류는 테스트 실패로 전파한다.
        for (Future<Boolean> future : futures) results.add(future.get(15, TimeUnit.SECONDS));
        return results;
    }

    private void assertBlockedInDatabase(int pid) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            if (Boolean.TRUE.equals(jdbc.queryForObject(
                    "SELECT cardinality(pg_blocking_pids(?)) > 0", Boolean.class, pid))) return;
            Thread.sleep(20);
        }
        throw new AssertionError("후행 입찰이 PostgreSQL 행 잠금을 기다리지 않았습니다.");
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(10, TimeUnit.SECONDS)) throw new AssertionError("동시 요청 대기 시간 초과");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    private TransactionTemplate transaction() {
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        return template;
    }

    private Long newProduct() {
        return jdbc.queryForObject("""
                INSERT INTO products(title, content, category, standard_price, owner_id, deadline)
                VALUES ('입찰 테스트', '내용', 'FURNITURE', 1000, ?, CURRENT_DATE + 1) RETURNING id
                """, Long.class, buyerId);
    }

    private ProductBidDto bid(Long id, int price) {
        return ProductBidDto.builder().productId(id).customerId(buyerId).bidPrice(price).build();
    }

    private List<Integer> prices(Long id) {
        return jdbc.queryForList("SELECT bid_price FROM bid_history WHERE product_id = ? ORDER BY id",
                Integer.class, id);
    }

    @Configuration(proxyBeanMethods = false)
    @EnableTransactionManagement
    static class TestConfig {
        @Bean(destroyMethod = "close")
        IsolatedDataSource dataSource(Environment env) throws Exception {
            return new IsolatedDataSource(new UnpooledDataSource("org.postgresql.Driver",
                    env.getRequiredProperty("spring.datasource.url"),
                    env.getRequiredProperty("spring.datasource.username"),
                    env.getRequiredProperty("spring.datasource.password")));
        }
        @Bean
        SqlSessionFactory sqlSessionFactory(DataSource source) throws Exception {
            var configuration = new org.apache.ibatis.session.Configuration();
            configuration.setMapUnderscoreToCamelCase(true);
            var factory = new SqlSessionFactoryBean();
            factory.setDataSource(source);
            factory.setConfiguration(configuration);
            factory.setTypeAliasesPackage("com.example.noticeboardservice.dto.product");
            factory.setMapperLocations(new ClassPathResource("mapper/ProductBidHistoryMapper.xml"));
            return factory.getObject();
        }
        @Bean
        MapperFactoryBean<ProductBidHistoryMapper> bidMapper(SqlSessionFactory factory) {
            var bean = new MapperFactoryBean<>(ProductBidHistoryMapper.class);
            bean.setSqlSessionFactory(factory);
            return bean;
        }
        @Bean ProductBidService firstBidService(ProductBidHistoryMapper mapper) {
            return new ProductBidServiceImpl(mapper);
        }
        @Bean ProductBidService secondBidService(ProductBidHistoryMapper mapper) {
            return new ProductBidServiceImpl(mapper);
        }
        @Bean PlatformTransactionManager transactionManager(DataSource source) {
            return new DataSourceTransactionManager(source);
        }
        @Bean JdbcTemplate jdbcTemplate(DataSource source) { return new JdbcTemplate(source); }
    }

    static class IsolatedDataSource extends AbstractDataSource implements AutoCloseable {
        private final DataSource delegate;
        private final String schema = "bid_it_" + UUID.randomUUID().toString().replace("-", "");

        IsolatedDataSource(DataSource delegate) throws Exception {
            this.delegate = delegate;
            new JdbcTemplate(delegate).execute("CREATE SCHEMA " + schema);
            try {
                String ddl = new ClassPathResource("schema-postgresql.sql")
                        .getContentAsString(StandardCharsets.UTF_8);
                new JdbcTemplate(this).execute(ddl);
            } catch (Exception e) {
                close();
                throw e;
            }
        }
        @Override public Connection getConnection() throws SQLException {
            return scoped(delegate.getConnection());
        }
        @Override public Connection getConnection(String username, String password) throws SQLException {
            return scoped(delegate.getConnection(username, password));
        }
        private Connection scoped(Connection connection) throws SQLException {
            try {
                connection.setSchema(schema);
                try (var statement = connection.createStatement()) {
                    statement.execute("SET lock_timeout = '8s'");
                    statement.execute("SET statement_timeout = '12s'");
                }
                return connection;
            } catch (SQLException e) {
                connection.close();
                throw e;
            }
        }
        @Override public void close() {
            // 이 테스트가 생성한 무작위 이름의 스키마만 삭제한다.
            if (!schema.matches("bid_it_[0-9a-f]{32}")) throw new IllegalStateException("잘못된 테스트 스키마");
            JdbcTemplate cleanup = new JdbcTemplate(delegate);
            cleanup.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
            if (cleanup.queryForObject("SELECT COUNT(*) FROM pg_namespace WHERE nspname = ?",
                    Long.class, schema) != 0) throw new IllegalStateException("테스트 스키마 정리 실패");
        }
    }
}
