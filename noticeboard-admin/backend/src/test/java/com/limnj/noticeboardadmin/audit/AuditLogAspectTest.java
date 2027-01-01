package com.limnj.noticeboardadmin.audit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.task.TaskRejectedException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

class AuditLogAspectTest {

    private AuditedService auditedService;

    @BeforeEach
    void setUp() {
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
        doThrow(new TaskRejectedException("큐가 가득 참")).when(publisher).publishEvent(any(Object.class));

        AspectJProxyFactory factory = new AspectJProxyFactory(new AuditedService());
        factory.addAspect(new AuditLogAspect(publisher));
        auditedService = factory.getProxy();
    }

    @Test
    @DisplayName("작업이 성공하면 이벤트 발행에 실패해도 결과를 반환한다")
    void returnsResultWhenPublishFails() {
        assertThat(auditedService.succeed()).isEqualTo("가입 완료");
    }

    @Test
    @DisplayName("작업이 실패하면 이벤트 발행에 실패해도 원래 예외를 던진다")
    void keepsOriginalExceptionWhenPublishFails() {
        assertThatThrownBy(auditedService::fail)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("중복된 회원");
    }

    static class AuditedService {
        @AuditLog(eventType = AuditLog.EventType.REGISTER_MEMBER, actionType = AuditLog.ActionType.CREATE)
        public String succeed() {
            return "가입 완료";
        }

        @AuditLog(eventType = AuditLog.EventType.REGISTER_MEMBER, actionType = AuditLog.ActionType.CREATE)
        public String fail() {
            throw new IllegalStateException("중복된 회원");
        }
    }

}