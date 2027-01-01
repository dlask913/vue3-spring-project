package com.limnj.noticeboardadmin.audit;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.aop.AopAutoConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.SimpleTransactionStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringJUnitConfig(AuditLogAsyncTest.TestConfig.class)
class AuditLogAsyncTest {

    @Autowired
    AuditedService auditedService;
    @MockBean
    AuditLogMapper auditLogMapper;
    @MockBean
    PlatformTransactionManager transactionManager;

    @Test
    @DisplayName("커밋에 실패하면 실패로 기록한다")
    void recordsFailureWhenCommitFails() {
        when(transactionManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        doThrow(new TransactionSystemException("커밋 실패")).when(transactionManager).commit(any());

        Assertions.assertThatThrownBy(() -> auditedService.save())
                .isInstanceOf(TransactionSystemException.class);
        
        ArgumentCaptor<AuditLogEvent> captor = ArgumentCaptor.forClass(AuditLogEvent.class);
        verify(auditLogMapper, timeout(5000)).insertAuditLog(captor.capture());
        assertThat(captor.getValue().isSuccess()).isFalse();
    }

    static class AuditedService {
        @Transactional
        @AuditLog(eventType = AuditLog.EventType.REGISTER_MEMBER, actionType = AuditLog.ActionType.CREATE)
        public String save() { return "가입 완료"; }
    }

    @Configuration
    @EnableTransactionManagement
    @Import({AopAutoConfiguration.class, AsyncConfig.class, AuditLogAspect.class, AuditLogEventListener.class})
    static class TestConfig {
        @Bean
        AuditedService auditedService() { return new AuditedService(); }
    }
}
