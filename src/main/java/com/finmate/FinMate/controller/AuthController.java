package com.finmate.FinMate.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {

    @GetMapping("/")
    @org.springframework.web.bind.annotation.ResponseBody
    public org.springframework.http.ResponseEntity<String> home() {
        // Trang chủ tối giản để Zalo xác thực domain
        String html = """
                <!DOCTYPE html>
                <html>
                <head>
                <meta charset="UTF-8">
                <meta name="zalo-platform-site-verification" content="EkIR2zdWBnqptViXjCyg3LNEc1Uvk4D1DJWs" />
                <title>FinMate</title>
                </head>
                <body>FinMate</body>
                </html>
                """;
        return org.springframework.http.ResponseEntity.ok()
                .contentType(org.springframework.http.MediaType.TEXT_HTML)
                .body(html);
    }

    @GetMapping("/login")
    public String login(@RequestParam(value = "error", required = false) String error,
                        @RequestParam(value = "expired", required = false) String expired,
                        @RequestParam(value = "logout", required = false) String logout,
                        Model model) {
        // Nếu user đã đăng nhập rồi, chuyển thẳng sang dashboard
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            return "redirect:/dashboard";
        }

        if (error != null) {
            model.addAttribute("errorMsg", "Đăng nhập thất bại. Vui lòng thử lại.");
        }
        if (expired != null) {
            model.addAttribute("errorMsg", "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.");
        }
        if (logout != null) {
            model.addAttribute("successMsg", "Đã đăng xuất thành công.");
        }

        return "login";
    }

    @GetMapping("/force-logout")
    public String forceLogout(HttpServletRequest request) {
        // Endpoint để xóa session hoàn toàn
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        return "redirect:/login";
    }
}
