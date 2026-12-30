package com.kishore.findit.config;

import com.kishore.findit.security.RestAccessDeniedHandler;
import com.kishore.findit.security.RestAuthenticationEntryPoint;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

/**
 * Security rules for the whole API.
 *
 * Public (no login needed):
 *   GET  /api/health
 *   POST /api/auth/register, /api/auth/login, /api/auth/logout
 *   GET  /api/items, /api/items/{id}, /api/items/search, /api/items/stats
 *
 * Login required (everything else), for example:
 *   GET    /api/auth/me
 *   GET    /api/items/mine
 *   POST   /api/items
 *   PUT    /api/items/{id}     (and only the owner - checked in ItemService)
 *   DELETE /api/items/{id}     (and only the owner - checked in ItemService)
 *
 * Authentication is session based: after login the server stores the user in
 * the HTTP session and the browser keeps a JSESSIONID cookie.
 */
@Configuration
public class SecurityConfig {

    /** BCrypt hashes passwords with a random salt; the plain password is never stored. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Checks an email + password against the database (used by the login endpoint). */
    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    /** Stores the logged-in user inside the HTTP session. */
    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityContextRepository securityContextRepository,
            RestAuthenticationEntryPoint authenticationEntryPoint,
            RestAccessDeniedHandler accessDeniedHandler) throws Exception {

        http
            // CSRF tokens are not used: the API accepts JSON only, CORS allows
            // only the FindIt frontend, and the session cookie is SameSite=Lax.
            .csrf(AbstractHttpConfigurer::disable)
            .cors(Customizer.withDefaults())
            // This is a REST API, so the browser login form, HTTP Basic and the
            // default /logout page are switched off. AuthController does login/logout.
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .logout(AbstractHttpConfigurer::disable)
            .securityContext(context -> context
                .securityContextRepository(securityContextRepository))
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint(authenticationEntryPoint)
                .accessDeniedHandler(accessDeniedHandler))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers("/api/health", "/error").permitAll()
                .requestMatchers(HttpMethod.POST,
                    "/api/auth/register", "/api/auth/login", "/api/auth/logout").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/items/mine").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/items", "/api/items/**").permitAll()
                .anyRequest().authenticated()
            );

        return http.build();
    }
}
