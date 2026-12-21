package com.finmate.FinMate.controller;

import com.finmate.FinMate.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class AuthController {

    @Autowired
    private AuthService authService;

    @Value("${recaptcha.site-key}")
    private String recaptchaSiteKey;

    // ==================== ROOT ====================

    @GetMapping("/")
    @ResponseBody
    public ResponseEntity<String> home() {
        String html = """
                <!DOCTYPE html>
                <html>
                <head>
                <meta charset="UTF-8">
                <meta name="zalo-platform-site-verification" content="EkIR2zdWBnqptViXjCyg3LNEc1Uvk4D1DJWs" />
                <title>FinMate</title>
                </head>
                <body><script>location.href='/login'</script></body>
                </html>
                """;
        return ResponseEntity.ok().contentType(MediaType.TEXT_HTML).body(html);
    }

    // ==================== LOGIN ====================

    @GetMapping("/login")
    public String login(@RequestParam(required = false) String error,
                        @RequestParam(required = false) String logout,
                        @RequestParam(required = false) String expired,
                        Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            return "redirect:/dashboard";
        }
        if (error != null) model.addAttribute("errorMsg", "Email hoặc mật khẩu không đúng.");
        if (logout != null) model.addAttribute("successMsg", "Đã đăng xuất thành công.");
        if (expired != null) model.addAttribute("errorMsg", "Phiên đăng nhập đã hết hạn.");
        model.addAttribute("recaptchaSiteKey", recaptchaSiteKey);
        return "login";
    }

    // ==================== REGISTER ====================

    @GetMapping("/register")
    public String registerPage(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            return "redirect:/dashboard";
        }
        model.addAttribute("recaptchaSiteKey", recaptchaSiteKey);
        return "register";
    }

    @PostMapping("/register")
    public String register(@RequestParam String name,
                           @RequestParam String email,
                           @RequestParam String password,
                           @RequestParam String confirmPassword,
                           @RequestParam(name = "g-recaptcha-response", required = false) String captcha,
                           Model model) {
        model.addAttribute("recaptchaSiteKey", recaptchaSiteKey);

        if (!authService.verifyRecaptcha(captcha)) {
            model.addAttribute("errorMsg", "Vui lòng xác minh reCAPTCHA.");
            return "register";
        }
        if (!password.equals(confirmPassword)) {
            model.addAttribute("errorMsg", "Mật khẩu xác nhận không khớp.");
            return "register";
        }
        if (password.length() < 8) {
            model.addAttribute("errorMsg", "Mật khẩu phải có ít nhất 8 ký tự.");
            return "register";
        }
        try {
            authService.register(name, email, password);
            model.addAttribute("successMsg", "Đăng ký thành công! Vui lòng kiểm tra email để xác minh tài khoản.");
            return "register";
        } catch (RuntimeException e) {
            model.addAttribute("errorMsg", e.getMessage());
            return "register";
        }
    }

    // ==================== VERIFY EMAIL ====================

    @GetMapping("/verify-email")
    public String verifyEmail(@RequestParam String token, Model model) {
        boolean success = authService.verifyEmail(token);
        model.addAttribute("success", success);
        return "verify-email";
    }

    // ==================== FORGOT PASSWORD ====================

    @GetMapping("/forgot-password")
    public String forgotPasswordPage(Model model) {
        model.addAttribute("recaptchaSiteKey", recaptchaSiteKey);
        return "forgot-password";
    }

    @PostMapping("/forgot-password")
    public String forgotPassword(@RequestParam String email,
                                 @RequestParam(name = "g-recaptcha-response", required = false) String captcha,
                                 Model model) {
        model.addAttribute("recaptchaSiteKey", recaptchaSiteKey);
        if (!authService.verifyRecaptcha(captcha)) {
            model.addAttribute("errorMsg", "Vui lòng xác minh reCAPTCHA.");
            return "forgot-password";
        }
        authService.sendPasswordResetEmail(email);
        model.addAttribute("successMsg", "Nếu email tồn tại, link đặt lại mật khẩu đã được gửi.");
        return "forgot-password";
    }

    // ==================== RESET PASSWORD ====================

    @GetMapping("/reset-password")
    public String resetPasswordPage(@RequestParam String token, Model model) {
        if (!authService.validateResetToken(token)) {
            model.addAttribute("error", "Link đặt lại mật khẩu không hợp lệ hoặc đã hết hạn.");
            return "reset-password";
        }
        model.addAttribute("token", token);
        return "reset-password";
    }

    @PostMapping("/reset-password")
    public String resetPassword(@RequestParam String token,
                                @RequestParam String password,
                                @RequestParam String confirmPassword,
                                Model model) {
        if (!password.equals(confirmPassword)) {
            model.addAttribute("error", "Mật khẩu xác nhận không khớp.");
            model.addAttribute("token", token);
            return "reset-password";
        }
        if (password.length() < 8) {
            model.addAttribute("error", "Mật khẩu phải có ít nhất 8 ký tự.");
            model.addAttribute("token", token);
            return "reset-password";
        }
        boolean success = authService.resetPassword(token, password);
        if (success) {
            model.addAttribute("successMsg", "Đặt lại mật khẩu thành công! Bạn có thể đăng nhập ngay.");
        } else {
            model.addAttribute("error", "Link không hợp lệ hoặc đã hết hạn.");
        }
        return "reset-password";
    }

    // ==================== FORCE LOGOUT ====================

    @GetMapping("/force-logout")
    public String forceLogout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
        SecurityContextHolder.clearContext();
        return "redirect:/login";
    }
}
