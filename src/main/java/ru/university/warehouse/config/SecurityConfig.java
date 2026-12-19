package ru.university.warehouse.config;

import java.util.Collections;

import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;

import jakarta.servlet.DispatcherType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ru.university.warehouse.jwt.JwtAuthEntryPoint;
import ru.university.warehouse.jwt.JwtAuthFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
@Slf4j
public class SecurityConfig {
        private static final String SWAGGER_UI_URL = "/swagger-ui/**";
        private static final String API_DOCS_URL = "/v3/api-docs/**";
        private static final String[] ALLOWED_URLS = {
                        SWAGGER_UI_URL, API_DOCS_URL, "/swagger-ui.html"
        };
        private final JwtAuthFilter jwtAuthFilter;
        private final JwtAuthEntryPoint jwtAuthEntryPoint;

        @Bean
        public AuthenticationManager authenticationManager(
                        AuthenticationConfiguration configuration) throws Exception {
                return configuration.getAuthenticationManager();
        }

        @Bean
        public SecurityFilterChain securityFilterChain(HttpSecurity http)
                        throws Exception {
                http
                                .csrf(AbstractHttpConfigurer::disable);
                http
                                .cors(cors -> cors.configurationSource(request -> {
                                        CorsConfiguration configuration = new CorsConfiguration();
                                        configuration.setAllowedMethods(Collections.singletonList("*"));
                                        configuration.setAllowCredentials(true);
                                        configuration.setAllowedHeaders(Collections.singletonList("*"));
                                        configuration.setMaxAge(3600L);
                                        return configuration;
                                }));
                http
                                .authorizeHttpRequests(authorize -> {
                                        authorize.dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll();
                                        authorize.requestMatchers(ALLOWED_URLS).permitAll();
                                        authorize.requestMatchers("/api/auth/login")
                                                        .permitAll();
                                        authorize.requestMatchers("/api/auth/refresh")
                                                        .permitAll();
                                        authorize.requestMatchers("/api/users/**", "/api/roles/**", "/api/permissions/**")
                                                        .hasAuthority("ADMIN");
                                        String[] warehousePaths = {"/api/clothes/**", "/api/clothes_category/**",
                                                        "/api/receipts/**", "/api/suppliers/**", "/api/reports/**",
                                                        "/api/stores/**", "/api/sales/**", "/api/stock-movements/**",
                                                        "/api/analytics/**"};
                                        authorize.requestMatchers(HttpMethod.GET, warehousePaths).hasAuthority("CLOTHES:READ");
                                        authorize.requestMatchers(HttpMethod.DELETE, warehousePaths).hasAuthority("CLOTHES:DELETE");
                                        authorize.requestMatchers(warehousePaths).hasAuthority("CLOTHES:WRITE");
                                        authorize.anyRequest().authenticated();
                                });
                http
                                .sessionManagement(session -> session.sessionCreationPolicy(
                                                SessionCreationPolicy.STATELESS));
                http
                                .exceptionHandling(exception -> exception.authenticationEntryPoint(jwtAuthEntryPoint)
                                        .accessDeniedHandler((request, response, denied) -> {
                                                log.warn("{} {} — 403", request.getMethod(), request.getRequestURI());
                                                new AccessDeniedHandlerImpl().handle(request, response, denied);
                                        }));
                http
                                // .formLogin(login -> login.loginProcessingUrl("/api/auth/login"))
                                .addFilterBefore(jwtAuthFilter,
                                                UsernamePasswordAuthenticationFilter.class);
                return http.build();
        }

        @Bean
        static PasswordEncoder passwordEncoder() {
                return new BCryptPasswordEncoder();
        }
}
