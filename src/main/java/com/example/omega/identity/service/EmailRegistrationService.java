package com.example.omega.identity.service;

import com.example.omega.common.exception.BusinessException;
import com.example.omega.identity.domain.User;
import com.example.omega.identity.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class EmailRegistrationService {
    private final JdbcTemplate db;
    private final JavaMailSender mail;
    private final PasswordEncoder passwords;
    private final UserRepository repository;
    private final UserService users;
    private final SecureRandom random = new SecureRandom();

    @Value("${spring.mail.username:}") private String sender;
    @Value("${spring.mail.password:}") private String mailPassword;

    private String normalize(String email) { return email.trim().toLowerCase(Locale.ROOT); }

    private void lock(String email) {
        db.query("SELECT pg_advisory_xact_lock(hashtext(?))", rs -> { }, email);
    }

    @Transactional
    public void sendCode(String address) {
        String email = normalize(address);
        if (sender.isBlank() || mailPassword.isBlank())
            throw new BusinessException("MAIL_NOT_CONFIGURED", "Отправка писем пока не настроена. Попробуйте позже.");
        lock(email);
        if (repository.existsByEmail(email))
            throw new BusinessException("EMAIL_EXISTS", "Этот email уже зарегистрирован. Войдите в аккаунт.");
        Instant now = Instant.now();
        var previous = db.queryForList("SELECT sent_at FROM email_registration_codes WHERE email=?", email);
        if (!previous.isEmpty() && ((Timestamp) previous.getFirst().get("sent_at")).toInstant().plusSeconds(60).isAfter(now))
            throw new BusinessException("CODE_COOLDOWN", "Повторный код можно запросить через минуту.");
        // A shared database budget bounds delivery across all clients and backend instances.
        db.update("INSERT INTO email_delivery_budget(day,sent) VALUES(CURRENT_DATE,0) ON CONFLICT DO NOTHING");
        if (db.update("UPDATE email_delivery_budget SET sent=sent+1 WHERE day=CURRENT_DATE AND sent<400") == 0)
            throw new BusinessException("MAIL_LIMIT", "Достигнут дневной лимит писем. Попробуйте завтра.");
        String code = String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
        db.update("""
            INSERT INTO email_registration_codes(email,code_hash,expires_at,sent_at,attempts) VALUES(?,?,?,?,0)
            ON CONFLICT(email) DO UPDATE SET code_hash=EXCLUDED.code_hash, expires_at=EXCLUDED.expires_at,
            sent_at=EXCLUDED.sent_at, attempts=0
            """, email, passwords.encode(code), Timestamp.from(now.plusSeconds(600)), Timestamp.from(now));
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(sender);
        message.setTo(email);
        message.setSubject("Omega — подтверждение email");
        message.setText("Код подтверждения: " + code + "\n\nКод действует 10 минут. Никому его не сообщайте.\nЕсли вы не регистрировались в Omega, проигнорируйте письмо.");
        try { mail.send(message); }
        catch (MailException ex) {
            throw new BusinessException("MAIL_UNAVAILABLE", "Не удалось отправить письмо. Попробуйте позже.");
        }
    }

    // Failed attempts must commit; account creation failures still roll back normally.
    @Transactional(noRollbackFor = InvalidCodeException.class)
    public User verify(String address, String code, String password, String name) {
        String email = normalize(address);
        lock(email);
        var rows = db.queryForList("SELECT * FROM email_registration_codes WHERE email=? FOR UPDATE", email);
        if (rows.isEmpty()) throw new InvalidCodeException();
        var row = rows.getFirst();
        if (((Number) row.get("attempts")).intValue() >= 5 ||
                !((Timestamp) row.get("expires_at")).toInstant().isAfter(Instant.now()))
            throw new InvalidCodeException();
        if (!passwords.matches(code, (String) row.get("code_hash"))) {
            db.update("UPDATE email_registration_codes SET attempts=attempts+1 WHERE email=?", email);
            throw new InvalidCodeException();
        }
        User user = users.registerCustomer(email, password, name.trim());
        user.setEmailVerified(true);
        db.update("DELETE FROM email_registration_codes WHERE email=?", email);
        return user;
    }

    public static class InvalidCodeException extends BusinessException {
        public InvalidCodeException() { super("INVALID_CODE", "Код неверный, истёк или исчерпаны попытки. Проверьте код или запросите новый."); }
    }
}
