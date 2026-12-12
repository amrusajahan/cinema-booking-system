package com.example.cinema.auth;

import com.example.cinema.common.ApiError;
import tools.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, ObjectMapper objectMapper) throws Exception {

        // Security failures happen in filters, BEFORE Spring MVC, so our @RestControllerAdvice
        // never sees them. We write the same ApiError JSON shape by hand.
        AuthenticationEntryPoint unauthorized = (req, res, ex) -> writeError(objectMapper, req, res,
                HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Please sign in to continue.");
        AccessDeniedHandler forbidden = (req, res, ex) -> writeError(objectMapper, req, res,
                HttpStatus.FORBIDDEN, "FORBIDDEN", "You don't have permission to do that.");

        http
                .csrf(AbstractHttpConfigurer::disable)                     // token in a header, not a cookie
                .cors(Customizer.withDefaults())                           // reuse our CorsConfig (see 8.7)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health").permitAll()
                        // ---- public: what customers need ----
                        .requestMatchers(HttpMethod.GET, "/api/ping", "/api/showtimes", "/api/showtimes/*/seats",
                                "/api/posters/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/bookings", "/api/auth/login").permitAll()
                        // ---- admin only ----
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/bookings/*").hasRole("ADMIN")
                        // ---- everything else: must at least be logged in (deny by default) ----
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e.authenticationEntryPoint(unauthorized).accessDeniedHandler(forbidden))
                .oauth2ResourceServer(o -> o
                        .authenticationEntryPoint(unauthorized)                // bad/expired token
                        .accessDeniedHandler(forbidden)
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));

        return http.build();
    }

    /** Maps the token's "roles": ["ADMIN"] claim to Spring authorities "ROLE_ADMIN" (what hasRole checks). */
    private static JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("roles");
        authorities.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }

    private static void writeError(ObjectMapper mapper, HttpServletRequest req, HttpServletResponse res,
                                   HttpStatus status, String code, String message) throws IOException {
        res.setStatus(status.value());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        mapper.writeValue(res.getOutputStream(), ApiError.of(status, code, message, req.getRequestURI()));
    }
}