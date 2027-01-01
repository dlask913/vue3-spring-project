package com.limnj.noticeboardadmin.audit;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Aspect
@Component
@Slf4j @RequiredArgsConstructor
@Order(Ordered.LOWEST_PRECEDENCE - 1)
public class AuditLogAspect {

    private final ApplicationEventPublisher eventPublisher;

    @Around("@annotation(auditLog)")
    public Object logExecution(ProceedingJoinPoint joinPoint, AuditLog auditLog) throws Throwable {
        String eventType = auditLog.eventType().toString();
        String actionType = auditLog.actionType().toString();

        long start = System.currentTimeMillis();
        try {
            Object result = joinPoint.proceed();

            publish(createAuditLogEvent(eventType, actionType, true, null));
            log.debug("SUCCESS - Action: [{}], eventType: [{}]", actionType, eventType);
            return result;
        } catch (Exception e) {
            publish(createAuditLogEvent(eventType, actionType, false, e.getMessage()));
            log.error("FAIL - Action: [{}], eventType: [{}], Reason: [{}]", actionType, eventType, e.getMessage());
            throw e;
        } finally {
            long executionTime = System.currentTimeMillis() - start;
            log.debug("Action: [{}], eventType: [{}], execution time: {}ms", actionType, eventType, executionTime);
        }
    }

    private void publish(AuditLogEvent event) {
        try {
            eventPublisher.publishEvent(event);
        } catch (Exception e) {
            log.error("감사 로그 발행 실패", e);
        }
    }

    private static AuditLogEvent createAuditLogEvent(String eventType, String actionType, boolean isSuccess, String message) {
        return AuditLogEvent.builder()
                .eventType(eventType)
                .actionType(actionType)
                .userId(0L)
                .username(getUsername())
                .ipAddress(getIpAddress())
                .isSuccess(isSuccess)
                .message(message)
                .build();
    }

    private static String getUsername() {
        String username = "anonymous";
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null && authentication.isAuthenticated()) {
            Object principal = authentication.getPrincipal();

            if (principal instanceof UserDetails) {
                username = ((UserDetails) principal).getUsername();
            } else {
                username = principal.toString();
            }
        }
        return username;
    }

    private static String getIpAddress() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            return attributes.getRequest().getRemoteAddr();
        }
        return null; // 웹 요청이 아닌 경우
    }
}
