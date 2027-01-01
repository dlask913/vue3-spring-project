package com.limnj.noticeboardadmin.audit;

import com.limnj.noticeboardadmin.exception.BizException;
import com.limnj.noticeboardadmin.exception.ErrorCode;
import com.limnj.noticeboardadmin.member.AdminMemberRequestDto;
import com.limnj.noticeboardadmin.member.MemberFixture;
import com.limnj.noticeboardadmin.member.MemberMapper;
import com.limnj.noticeboardadmin.member.MemberService;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

@SpringBootTest(properties = "logging.level.com.limnj.noticeboardadmin.audit=debug")
@Transactional
@ActiveProfiles("test")
public class MemberAuditLogTest {

    @Autowired
    MemberService memberServiceImpl;
    @MockBean
    AuditLogMapper auditLogMapper;
    @Autowired
    MemberMapper memberMapper;

    @Test
    void saveAdminMemberWithSuccessAuditLog() {
        AdminMemberRequestDto request = MemberFixture.createMemberRequest();

        memberServiceImpl.saveAdminMember(request);

        ArgumentCaptor<AuditLogEvent> captor = ArgumentCaptor.forClass(AuditLogEvent.class);

        verify(auditLogMapper, timeout(5000)).insertAuditLog(captor.capture());
        assertThat(captor.getValue().getEventType()).isEqualTo("REGISTER_MEMBER");
        assertThat(captor.getValue().isSuccess()).isTrue();
    }

    @Test
    void saveAdminMemberWithFailAuditLog() {
        AdminMemberRequestDto request = MemberFixture.createMemberRequest();
        memberMapper.saveAdminMember(request);

        Assertions.assertThatThrownBy(() -> memberServiceImpl.saveAdminMember(request))
                .isInstanceOf(BizException.class)
                .hasMessage(ErrorCode.MEMBER_DUPLICATE.getDescription());

        ArgumentCaptor<AuditLogEvent> captor = ArgumentCaptor.forClass(AuditLogEvent.class);

        verify(auditLogMapper, timeout(5000)).insertAuditLog(captor.capture());

        AuditLogEvent event = captor.getValue();
        assertThat(event.getEventType()).isEqualTo("REGISTER_MEMBER");
        assertThat(event.isSuccess()).isFalse();
        assertThat(event.getMessage()).isEqualTo(ErrorCode.MEMBER_DUPLICATE.getDescription());
    }

}
