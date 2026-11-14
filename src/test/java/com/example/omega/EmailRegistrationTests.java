package com.example.omega;

import com.example.omega.identity.service.EmailRegistrationService;
import com.example.omega.common.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import java.util.UUID;
import java.util.regex.Pattern;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties={"spring.mail.password=test-only"})
class EmailRegistrationTests {
    @Autowired EmailRegistrationService registration;
    @Autowired JdbcTemplate db;
    @Autowired PlatformTransactionManager transactions;
    @MockitoBean JavaMailSender mail;

    private String email() { return "verification-test-" + UUID.randomUUID() + "@example.test"; }
    private String code() {
        var capture = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail, atLeastOnce()).send(capture.capture());
        return Pattern.compile("[0-9]{6}").matcher(capture.getValue().getText()).results().findFirst().orElseThrow().group();
    }
    private void clean(String email) {
        db.update("DELETE FROM users WHERE email=?", email);
        db.update("DELETE FROM email_registration_codes WHERE email=?", email);
    }
    @Test void failedAttemptsCommitAndBlockCorrectCodeAfterFiveFailures() {
        String email=email();
        try {
            registration.sendCode(email);
            String correct=code(), wrong=correct.equals("000000")?"111111":"000000";
            for(int i=0;i<5;i++) assertThatThrownBy(()->registration.verify(email,wrong,"Password-12345","Test"))
                    .isInstanceOf(EmailRegistrationService.InvalidCodeException.class);
            assertThat(db.queryForObject("SELECT attempts FROM email_registration_codes WHERE email=?",Integer.class,email)).isEqualTo(5);
            assertThatThrownBy(()->registration.verify(email,correct,"Password-12345","Test"))
                    .isInstanceOf(EmailRegistrationService.InvalidCodeException.class);
        } finally { clean(email); }
    }
    @Test void codeIsHashedSingleUseAndCreatesVerifiedAccount() {
        String email=email();
        try {
            registration.sendCode(email);
            String code=code();
            assertThat(db.queryForObject("SELECT code_hash FROM email_registration_codes WHERE email=?",String.class,email)).isNotEqualTo(code);
            assertThat(registration.verify(email,code,"Password-12345","Test").getEmailVerified()).isTrue();
            assertThat(db.queryForObject("SELECT email_verified FROM users WHERE email=?",Boolean.class,email)).isTrue();
            assertThatThrownBy(()->registration.verify(email,code,"Password-12345","Test"))
                    .isInstanceOf(EmailRegistrationService.InvalidCodeException.class);
        } finally { clean(email); }
    }
    @Test void expiredCodesAndImmediateResendsAreRejected() {
        String email=email();
        try {
            registration.sendCode(email);
            String code=code();
            assertThatThrownBy(()->registration.sendCode(email)).isInstanceOf(BusinessException.class);
            db.update("UPDATE email_registration_codes SET expires_at=NOW()-INTERVAL '1 minute' WHERE email=?",email);
            assertThatThrownBy(()->registration.verify(email,code,"Password-12345","Test"))
                    .isInstanceOf(EmailRegistrationService.InvalidCodeException.class);
        } finally { clean(email); }
    }
    @Test void deliveryFailureDoesNotLeavePendingCode() {
        String email=email();
        doThrow(new MailSendException("test")).when(mail).send(any(SimpleMailMessage.class));
        assertThatThrownBy(()->registration.sendCode(email)).isInstanceOf(BusinessException.class);
        assertThat(db.queryForObject("SELECT count(*) FROM email_registration_codes WHERE email=?",Integer.class,email)).isZero();
    }
    @Test void sharedDailyBudgetStopsDelivery() {
        new TransactionTemplate(transactions).executeWithoutResult(status -> {
            db.update("INSERT INTO email_delivery_budget(day,sent) VALUES(CURRENT_DATE,400) ON CONFLICT(day) DO UPDATE SET sent=400");
            assertThatThrownBy(()->registration.sendCode(email())).isInstanceOf(BusinessException.class);
            verifyNoInteractions(mail);
            status.setRollbackOnly();
        });
    }
}
