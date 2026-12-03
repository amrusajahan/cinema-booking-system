package com.example.cinema.auth;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(AuthenticationManager authenticationManager, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    /** Throws an AuthenticationException (-> 401) on wrong credentials or a disabled account. */
    public LoginResponse login(String username, String password) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(username, password));
        JwtService.IssuedToken token = jwtService.issue(authentication);
        return new LoginResponse(token.value(), "Bearer", token.expiresAt(), authentication.getName(), token.roles());
    }
}