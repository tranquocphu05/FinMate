package com.finmate.FinMate.service;

import com.finmate.FinMate.entity.AppUser;
import com.finmate.FinMate.entity.PasswordResetToken;
import com.finmate.FinMate.repository.AppUserRepository;
import com.finmate.FinMate.repository.PasswordResetTokenRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private PasswordResetTokenRepository resetTokenRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JavaMailSender mailSender;

    @Value("${app.base-url}")
    private String baseUrl;

    @Value("${recaptcha.secret-key}")
    private String recaptchaSecretKey;

    // ==================== REGISTER ====================

    public void register(String name, String email, String password) {
        if (userRepository.existsByEmail(email)) {
            throw new RuntimeException("Email đã được sử dụng");
        }

        String token = UUID.randomUUID().toString();
        AppUser user = new AppUser(email, passwordEncoder.encode(password), name, AppUser.AuthProvider.LOCAL);
        user.setVerificationToken(token);
        user.setVerificationTokenExpiry(LocalDateTime.now().plusHours(24));
        userRepository.save(user);

        sendVerificationEmail(email, name, token);
    }

    private void sendVerificationEmail(String email, String name, String token) {
        String link = baseUrl + "/verify-email?token=" + token;
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(email);
        message.setSubject("FinMate - Xác minh email của bạn");
        message.setText(
                "Xin chào " + name + ",\n\n" +
                "Cảm ơn bạn đã đăng ký FinMate!\n\n" +
                "Vui lòng bấm vào link dưới để xác minh email:\n" +
                link + "\n\n" +
                "Link có hiệu lực trong 24 giờ.\n\n" +
                "FinMate Team"
        );
        mailSender.send(message);
    }

    // ==================== VERIFY EMAIL ====================

    public boolean verifyEmail(String token) {
        Optional<AppUser> opt = userRepository.findByVerificationToken(token);
        if (opt.isEmpty()) return false;

        AppUser user = opt.get();
        if (user.getVerificationTokenExpiry() == null ||
            LocalDateTime.now().isAfter(user.getVerificationTokenExpiry())) {
            return false;
        }

        user.setEmailVerified(true);
        user.setVerificationToken(null);
        user.setVerificationTokenExpiry(null);
        userRepository.save(user);
        return true;
    }

    // ==================== FORGOT PASSWORD ====================

    public void sendPasswordResetEmail(String email) {
        Optional<AppUser> opt = userRepository.findByEmail(email);
        if (opt.isEmpty()) return; // Không tiết lộ email tồn tại hay không

        AppUser user = opt.get();
        if (user.getProvider() != AppUser.AuthProvider.LOCAL) return;

        // Xóa token cũ
        resetTokenRepository.deleteByUserId(user.getId());

        String token = UUID.randomUUID().toString();
        PasswordResetToken resetToken = new PasswordResetToken(
                token, user, LocalDateTime.now().plusHours(1));
        resetTokenRepository.save(resetToken);

        String link = baseUrl + "/reset-password?token=" + token;
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(email);
        message.setSubject("FinMate - Đặt lại mật khẩu");
        message.setText(
                "Xin chào " + user.getName() + ",\n\n" +
                "Bạn đã yêu cầu đặt lại mật khẩu FinMate.\n\n" +
                "Bấm vào link dưới để đặt lại:\n" +
                link + "\n\n" +
                "Link có hiệu lực trong 1 giờ.\n" +
                "Nếu bạn không yêu cầu, hãy bỏ qua email này.\n\n" +
                "FinMate Team"
        );
        mailSender.send(message);
    }

    // ==================== RESET PASSWORD ====================

    public boolean validateResetToken(String token) {
        Optional<PasswordResetToken> opt = resetTokenRepository.findByToken(token);
        if (opt.isEmpty()) return false;
        PasswordResetToken t = opt.get();
        return !t.isUsed() && !t.isExpired();
    }

    public boolean resetPassword(String token, String newPassword) {
        Optional<PasswordResetToken> opt = resetTokenRepository.findByToken(token);
        if (opt.isEmpty()) return false;

        PasswordResetToken resetToken = opt.get();
        if (resetToken.isUsed() || resetToken.isExpired()) return false;

        AppUser user = resetToken.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        resetToken.setUsed(true);
        resetTokenRepository.save(resetToken);
        return true;
    }

    // ==================== RECAPTCHA ====================

    @SuppressWarnings("unchecked")
    public boolean verifyRecaptcha(String recaptchaResponse) {
        if (recaptchaResponse == null || recaptchaResponse.isBlank()) return false;
        try {
            RestTemplate restTemplate = new RestTemplate();
            String url = "https://www.google.com/recaptcha/api/siteverify" +
                    "?secret=" + recaptchaSecretKey +
                    "&response=" + recaptchaResponse;
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);
            if (response == null) return false;
            return Boolean.TRUE.equals(response.get("success"));
        } catch (Exception e) {
            return false;
        }
    }
}
