package com.finmate.FinMate.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ClearCacheController {

    @GetMapping("/clear-cache")
    public String clearCache(HttpServletRequest request, HttpServletResponse response) {
        // Xóa session
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        
        // Clear security context
        SecurityContextHolder.clearContext();
        
        // Set cache control headers để browser không cache
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setHeader("Expires", "0");
        
        System.out.println("🧹 Cache cleared! Redirecting to login...");
        
        // Redirect về login
        return "redirect:/login?cache=cleared";
    }
}
