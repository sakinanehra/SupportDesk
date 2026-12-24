package com.supportdesk.config;

import com.supportdesk.security.AccountStatusFilter;
import com.supportdesk.security.CsrfCookieFilter;
import com.supportdesk.security.CustomUserDetailsService;
import com.supportdesk.security.RateLimitFilter;
import com.supportdesk.security.SecurityErrorWriter;
import com.supportdesk.user.service.UserService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    static final String SESSION_COOKIE_NAME = "SUPPORTDESK_SESSION";

    // The frontend uses no inline scripts or styles, so a strict policy blocks injected scripts (XSS defence in depth).
    private static final String CONTENT_SECURITY_POLICY = "default-src 'self'; script-src 'self'; "
            + "style-src 'self'; img-src 'self' data:; font-src 'self'; connect-src 'self'; "
            + "frame-ancestors 'none'; base-uri 'self'; form-action 'self'";

    // static: the PasswordEncoder is needed by services, so it must not depend on this class being fully built.
    @Bean
    public static PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(CustomUserDetailsService userDetailsService,
                                                       PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   SecurityErrorWriter errorWriter,
                                                   UserService userService,
                                                   Environment environment) throws Exception {
        boolean devProfile = environment.acceptsProfiles(Profiles.of("dev"));
        int rateLimitPerMinute = environment.getProperty(
                "supportdesk.security.rate-limit.requests-per-minute", Integer.class, 30);

        // CSRF token lives in a cookie that JavaScript can read; it must be echoed in the X-XSRF-TOKEN header.
        CookieCsrfTokenRepository csrfRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrfRepository.setCookieCustomizer(cookie -> cookie.sameSite("Lax"));

        http
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfRepository)
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies(SESSION_COOKIE_NAME)
                        .logoutSuccessHandler((request, response, authentication) ->
                                errorWriter.writeSuccess(response, "You have been signed out.")))
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint((request, response, ex) ->
                                errorWriter.writeError(response, HttpStatus.UNAUTHORIZED,
                                        "Authentication required. Please sign in."))
                        .accessDeniedHandler((request, response, ex) -> errorWriter.writeError(
                                response, HttpStatus.FORBIDDEN,
                                ex instanceof CsrfException
                                        ? "Security token missing or invalid. Please refresh the page and try again."
                                        : "You do not have permission to perform this action.")))
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers(HttpMethod.GET,
                            "/api/system/health", "/api/auth/csrf", "/api/companies/public/*").permitAll();
                    auth.requestMatchers(HttpMethod.POST,
                            "/api/auth/login", "/api/auth/register", "/api/companies").permitAll();
                    if (devProfile) {
                        auth.requestMatchers("/api/dev/**").permitAll();
                    }
                    auth.requestMatchers("/api/**").authenticated();
                    auth.anyRequest().permitAll(); // static pages; real data is only reachable through /api
                })
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp.policyDirectives(CONTENT_SECURITY_POLICY)))
                .addFilterBefore(new RateLimitFilter(rateLimitPerMinute, errorWriter), CsrfFilter.class)
                .addFilterAfter(new CsrfCookieFilter(), CsrfFilter.class)
                .addFilterBefore(new AccountStatusFilter(userService, errorWriter), AuthorizationFilter.class);

        return http.build();
    }
}
