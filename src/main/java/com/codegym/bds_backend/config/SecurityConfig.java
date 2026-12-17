package com.codegym.bds_backend.config;

import com.codegym.bds_backend.auth.JwtAuthenticationFilter;
import com.codegym.bds_backend.auth.JwtService;
import com.codegym.bds_backend.auth.TaiKhoanHopLeChecker;
import com.codegym.bds_backend.auth.TokenBlacklistService;
import com.codegym.bds_backend.common.log.TaiKhoanMdcFilter;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Slf4j
@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {
    private final AppProperties props;
    private final JwtService jwtService;
    private final TokenBlacklistService tokenBlacklistService;
    private final TaiKhoanHopLeChecker taiKhoanHopLeChecker;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        .requestMatchers("/api/v1/auth/me", "/api/v1/auth/logout", "/api/v1/auth/change-password")
                                .authenticated()
                        .requestMatchers("/api/v1/auth/**").permitAll()
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/ws/**").permitAll()

                        .requestMatchers("/api/v1/bat-dong-san/moi-dang").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/bat-dong-san/quan-ly")
                                .hasAnyRole("ADMIN", "NHAN_VIEN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/bat-dong-san/*/nhu-cau-phu-hop")
                                .hasAnyRole("ADMIN", "NHAN_VIEN")

                        .requestMatchers(HttpMethod.GET, "/api/v1/bat-dong-san/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/du-an/lua-chon").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/du-an", "/api/v1/du-an/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/thong-bao/cua-toi", "/api/v1/thong-bao/chua-doc")
                                .authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/v1/thong-bao/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/ho-tro/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/header/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/footer/**").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((req, res, e) -> {
                            log.warn("Chưa xác thực 401: {} {}", req.getMethod(), req.getRequestURI());
                            writeError(res, HttpServletResponse.SC_UNAUTHORIZED, "Vui lòng đăng nhập");
                        })
                        .accessDeniedHandler((req, res, e) -> {
                            log.warn("Từ chối truy cập 403: {} {}", req.getMethod(), req.getRequestURI());
                            writeError(res, HttpServletResponse.SC_FORBIDDEN,
                                    "Bạn không có quyền thực hiện chức năng này");
                        }))

                .addFilterBefore(
                        new JwtAuthenticationFilter(jwtService, tokenBlacklistService, taiKhoanHopLeChecker),
                        UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(new TaiKhoanMdcFilter(), JwtAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(props.cors().allowedOrigins());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    private static void writeError(HttpServletResponse res, int status, String message) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json");
        res.setCharacterEncoding(StandardCharsets.UTF_8.name());
        res.getWriter().write("{\"success\":false,\"data\":null,\"message\":\"" + message + "\",\"errors\":null}");
    }
}
