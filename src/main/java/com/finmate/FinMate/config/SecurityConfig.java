package com.finmate.FinMate.config;

import com.finmate.FinMate.service.AppUserDetailsService;
import com.finmate.FinMate.service.ZaloOAuth2UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private ZaloOAuth2UserService zaloOAuth2UserService;

    @Autowired
    private AppUserDetailsService appUserDetailsService;

    @Autowired
    private ClientRegistrationRepository clientRegistrationRepository;

    @Autowired
    private ZaloTokenResponseClient zaloTokenResponseClient;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(appUserDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authenticationProvider(authenticationProvider())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/", "/login", "/register", "/verify-email",
                    "/forgot-password", "/reset-password",
                    "/force-logout", "/css/**", "/js/**", "/images/**",
                    "/error", "/favicon.ico", "/zalo-verifier*"
                ).permitAll()
                .anyRequest().authenticated()
            )
            // Form login (email/password)
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login/process")
                .usernameParameter("email")
                .passwordParameter("password")
                .successHandler(formLoginSuccessHandler())
                .failureHandler(new SimpleUrlAuthenticationFailureHandler("/login?error=true"))
                .permitAll()
            )
            // OAuth2 login (Zalo)
            .oauth2Login(oauth2 -> oauth2
                .loginPage("/login")
                .successHandler(oAuth2SuccessHandler())
                .failureHandler(new SimpleUrlAuthenticationFailureHandler("/login?error=true"))
                .authorizationEndpoint(endpoint -> endpoint
                    .authorizationRequestResolver(
                        new ZaloOAuth2AuthorizationRequestResolver(clientRegistrationRepository)
                    )
                )
                .tokenEndpoint(token -> token
                    .accessTokenResponseClient(zaloTokenResponseClient)
                )
                .userInfoEndpoint(userInfo -> userInfo
                    .userService(zaloOAuth2UserService)
                )
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessHandler(logoutSuccessHandler())
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .clearAuthentication(true)
                .permitAll()
            )
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((request, response, authException) -> {
                    String uri = request.getRequestURI();
                    if (uri != null && uri.startsWith("/api/")) {
                        response.setStatus(401);
                        response.setContentType("application/json;charset=UTF-8");
                        response.getWriter().write("{\"error\":\"Phiên đăng nhập đã hết hạn\"}");
                    } else {
                        response.sendRedirect("/login");
                    }
                })
            )
            .csrf(csrf -> csrf.disable());

        return http.build();
    }

    @Bean
    public AuthenticationSuccessHandler formLoginSuccessHandler() {
        return (request, response, authentication) -> {
            System.out.println("[AUTH] Form Login SUCCESS! User: " + authentication.getName());
            response.sendRedirect("/dashboard");
        };
    }

    @Bean
    public AuthenticationSuccessHandler oAuth2SuccessHandler() {
        return (request, response, authentication) -> {
            System.out.println("[AUTH] OAuth2 Login SUCCESS! User: " + authentication.getName());
            response.sendRedirect("/dashboard");
        };
    }

    @Bean
    public LogoutSuccessHandler logoutSuccessHandler() {
        return (request, response, authentication) -> {
            HttpSession session = request.getSession(false);
            if (session != null) session.invalidate();
            SecurityContextHolder.clearContext();
            response.sendRedirect("/login?logout=true");
        };
    }
}
