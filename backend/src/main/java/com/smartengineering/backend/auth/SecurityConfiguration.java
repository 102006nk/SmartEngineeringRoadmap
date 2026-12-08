package com.smartengineering.backend.auth;

import java.io.IOException;
import java.util.Locale;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@org.springframework.context.annotation.Profile("!roadmap")
public class SecurityConfiguration {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public BearerTokenFilter bearerTokenFilter(
            SessionTokenService sessionTokenService) {
        return new BearerTokenFilter(sessionTokenService);
    }

    @Bean
    public FilterRegistrationBean<BearerTokenFilter>
            bearerTokenFilterRegistration(
                    BearerTokenFilter bearerTokenFilter) {
        FilterRegistrationBean<BearerTokenFilter> registration =
                new FilterRegistrationBean<>(bearerTokenFilter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public UserDetailsService userDetailsService(
            UserAccountDAO userAccountDAO) {
        return email -> userAccountDAO.findByEmail(
                        email.trim().toLowerCase(Locale.ROOT)
                )
                .map(account -> User.withUsername(account.email())
                        .password(account.passwordHash() == null
                                ? ""
                                : account.passwordHash())
                        .authorities("ROLE_" + account.role())
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Email or password is incorrect."
                ));
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            BearerTokenFilter bearerTokenFilter) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .dispatcherTypeMatchers(DispatcherType.ERROR)
                        .permitAll()
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/login",
                                "/api/auth/register",
                                "/api/auth/forgot-password",
                                "/api/auth/reset-password",
                                "/api/auth/google",
                                "/api/auth/github"
                        ).permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/health")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/careers/**")
                        .permitAll()
                        .requestMatchers("/api/admin/**")
                        .hasRole("ADMIN")
                        .requestMatchers(
                                "/api/dashboard/**",
                                "/api/profile/**",
                                "/api/student-skills/**",
                                "/api/roadmaps/**",
                                "/api/roadmap-items/**",
                                "/api/tasks/**",
                                "/api/study-schedule/**",
                                "/api/resources/**",
                                "/api/resource-progress/**",
                                "/api/study-schedules/**"
                        ).hasRole("STUDENT")
                        .anyRequest().authenticated())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(
                                (request, response, exception) ->
                                        writeError(
                                                response,
                                                HttpStatus.UNAUTHORIZED,
                                                "Authentication is required."
                                        )
                        )
                        .accessDeniedHandler(
                                (request, response, exception) ->
                                        writeError(
                                                response,
                                                HttpStatus.FORBIDDEN,
                                                "You are not allowed to perform this action."
                                        )
                        ))
                .addFilterBefore(
                        bearerTokenFilter,
                        UsernamePasswordAuthenticationFilter.class
                );
        return http.build();
    }

    private void writeError(
            HttpServletResponse response,
            HttpStatus status,
            String detail) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(
                "{\"status\":" + status.value() +
                        ",\"detail\":\"" + detail + "\"}"
        );
    }
}
