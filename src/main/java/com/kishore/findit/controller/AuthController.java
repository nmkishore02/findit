package com.kishore.findit.controller;

import com.kishore.findit.dto.LoginRequest;
import com.kishore.findit.dto.RegisterRequest;
import com.kishore.findit.dto.UserResponse;
import com.kishore.findit.model.User;
import com.kishore.findit.security.LoginAttemptService;
import com.kishore.findit.service.UserService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/** Register, login, logout and "who am I" endpoints. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final LoginAttemptService loginAttemptService;

    public AuthController(UserService userService,
                          AuthenticationManager authenticationManager,
                          SecurityContextRepository securityContextRepository,
                          LoginAttemptService loginAttemptService) {
        this.userService = userService;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.loginAttemptService = loginAttemptService;
    }

    // REGISTER
    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(
            @Valid @RequestBody RegisterRequest request) {

        User savedUser = userService.register(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(userBody("Registration successful", savedUser));
    }

    // LOGIN
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        String email = UserService.normalizeEmail(request.getEmail());

        // Too many wrong passwords recently? Stop here with HTTP 429.
        loginAttemptService.assertNotLocked(email);

        Authentication authentication;
        try {
            // Throws BadCredentialsException (-> HTTP 401) if the email or password is wrong.
            authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(email, request.getPassword()));
        } catch (BadCredentialsException exception) {
            loginAttemptService.recordFailure(email);
            throw exception;
        }
        loginAttemptService.recordSuccess(email);

        // Give the browser a brand-new session id at login (prevents session fixation).
        if (httpRequest.getSession(false) != null) {
            httpRequest.changeSessionId();
        }

        // Remember the logged-in user in the HTTP session.
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, httpRequest, httpResponse);

        User user = userService.findCurrentUser(authentication)
                .orElseThrow(() -> new InsufficientAuthenticationException("Not logged in"));

        return ResponseEntity.ok(userBody("Login successful", user));
    }

    // CHECK CURRENT USER
    @GetMapping("/me")
    public UserResponse currentUser(Authentication authentication) {
        User user = userService.findCurrentUser(authentication)
                .orElseThrow(() -> new InsufficientAuthenticationException("Not logged in"));

        return UserResponse.from(user);
    }

    // LOGOUT
    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout(HttpServletRequest httpRequest) {

        HttpSession session = httpRequest.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();

        return ResponseEntity.ok(Map.of("message", "Logout successful"));
    }

    private static Map<String, Object> userBody(String message, User user) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("message", message);
        body.put("id", user.getId());
        body.put("name", user.getName());
        body.put("email", user.getEmail());
        return body;
    }
}
