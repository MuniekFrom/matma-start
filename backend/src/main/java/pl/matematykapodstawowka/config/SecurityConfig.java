package pl.matematykapodstawowka.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.header.writers.StaticHeadersWriter;
import pl.matematykapodstawowka.account.persistence.UserAccountRepository;
import pl.matematykapodstawowka.account.persistence.UserRole;
import pl.matematykapodstawowka.account.security.AccountSecurityService;
import pl.matematykapodstawowka.account.security.IssuedAdminChallenge;
import pl.matematykapodstawowka.account.security.LoginAttemptService;
import pl.matematykapodstawowka.account.security.PasswordChangeSessionFilter;
import pl.matematykapodstawowka.account.security.ratelimit.RateLimitAction;
import pl.matematykapodstawowka.account.security.ratelimit.RequestRateLimitService;
import pl.matematykapodstawowka.common.error.TooManyRequestsException;
import pl.matematykapodstawowka.monitoring.ApplicationMonitoringService;
import pl.matematykapodstawowka.monitoring.MonitoringTokenFilter;

import java.nio.charset.StandardCharsets;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String API_CSP_REPORT_ONLY = "default-src 'none'; base-uri 'none'; form-action 'none'; frame-ancestors 'none'; object-src 'none'";
    private static final String PERMISSIONS_POLICY = "accelerometer=(), autoplay=(), camera=(), display-capture=(), encrypted-media=(), fullscreen=(), geolocation=(), gyroscope=(), magnetometer=(), microphone=(), payment=(), picture-in-picture=(), publickey-credentials-get=(), screen-wake-lock=(), usb=()";

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            LoginAttemptService loginAttemptService,
            AccountSecurityService accountSecurityService,
            RequestRateLimitService rateLimitService,
            UserAccountRepository userRepository,
            SessionRegistry sessionRegistry,
            PasswordChangeSessionFilter passwordChangeSessionFilter,
            MonitoringTokenFilter monitoringTokenFilter,
            ApplicationMonitoringService monitoring,
            @Value("${app.security.secure-cookies:false}") boolean secureCookies,
            @Value("${server.servlet.session.cookie.name:JSESSIONID}") String sessionCookieName
    ) throws Exception {
        CookieCsrfTokenRepository csrfRepository = csrfTokenRepository(secureCookies);

        CsrfTokenRequestAttributeHandler csrfRequestHandler = new CsrfTokenRequestAttributeHandler();
        csrfRequestHandler.setCsrfRequestAttributeName("_csrf");

        http
                .cors(Customizer.withDefaults())
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp
                                .policyDirectives(API_CSP_REPORT_ONLY)
                                .reportOnly()
                        )
                        .referrerPolicy(referrer -> referrer
                                .policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER)
                        )
                        .addHeaderWriter(new StaticHeadersWriter("Permissions-Policy", PERMISSIONS_POLICY))
                )
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfRepository)
                        .csrfTokenRequestHandler(csrfRequestHandler)
                )
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/prometheus").permitAll()
                        .requestMatchers("/api/auth/csrf", "/api/auth/register", "/api/auth/login", "/api/auth/password/**", "/api/auth/verification/**", "/api/auth/verify-email", "/api/auth/guardian-consent", "/api/auth/admin-code").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/minigames/*/rounds").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/auth/me", "/api/auth/logout", "/api/profile/**", "/api/progress/**", "/api/diagnostics/**", "/api/mistake-notebook/**", "/api/achievements", "/api/achievements/**", "/api/minigames/**", "/api/points", "/api/points/**", "/api/math-help/**", "/api/matura/**").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/exercises/*/check").permitAll()
                        .requestMatchers("/api/**").denyAll()
                        .anyRequest().permitAll()
                )
                .formLogin(form -> form
                        .loginProcessingUrl("/api/auth/login")
                        .usernameParameter("identifier")
                        .passwordParameter("password")
                        .successHandler((request, response, authentication) -> {
                            String identifier = request.getParameter("identifier");
                            if (loginAttemptService.isBlocked(identifier)) {
                                monitoring.authenticationFailed(true);
                                clearAuthentication(request, sessionRegistry);
                                writeJson(response, 429, "{\"code\":\"TOO_MANY_REQUESTS\",\"message\":\"Logowanie zostało czasowo zablokowane. Spróbuj ponownie za 15 minut.\"}");
                                return;
                            }
                            var user = userRepository.findBySecurityPrincipal(authentication.getName()).orElseThrow();
                            if (user.getRole() == UserRole.ADMIN) {
                                try {
                                    rateLimitService.check(
                                            RateLimitAction.ADMIN_CODE_ISSUE,
                                            request,
                                            UserAccountRepository.securityPrincipal(user.getId())
                                    );
                                } catch (TooManyRequestsException exception) {
                                    clearAuthentication(request, sessionRegistry);
                                    response.setHeader("Retry-After", Long.toString(exception.getRetryAfterSeconds()));
                                    writeJson(response, 429, "{\"code\":\"TOO_MANY_REQUESTS\",\"message\":\"Za dużo próśb o kod administratora. Spróbuj ponownie później.\"}");
                                    return;
                                }
                                loginAttemptService.clear(identifier);
                                IssuedAdminChallenge challenge = accountSecurityService.issueAdminCode(user.getNickname());
                                monitoring.adminChallengeIssued();
                                clearAuthentication(request, sessionRegistry);
                                writeJson(response, 202, "{\"authenticated\":false,\"requiresAdminCode\":true,\"challengeId\":\"" + challenge.challengeId() + "\",\"maskedEmail\":\"" + challenge.maskedEmail() + "\"}");
                                return;
                            }
                            loginAttemptService.clear(identifier);
                            monitoring.authenticationSucceeded();
                            var authenticatedSession = request.getSession(true);
                            authenticatedSession.setAttribute(PasswordChangeSessionFilter.SESSION_PASSWORD_FINGERPRINT, user.getPasswordHash());
                            sessionRegistry.registerNewSession(authenticatedSession.getId(), authentication.getPrincipal());
                            writeJson(response, 200, "{\"authenticated\":true,\"requiresAdminCode\":false}");
                        })
                        .failureHandler((request, response, exception) -> {
                            boolean blocked = loginAttemptService.recordFailure(request.getParameter("identifier"));
                            monitoring.authenticationFailed(blocked);
                            if (blocked) {
                                writeJson(response, 429, "{\"code\":\"TOO_MANY_REQUESTS\",\"message\":\"Za dużo nieudanych prób. Logowanie zablokowano na 15 minut.\"}");
                            } else {
                                writeJson(response, 401, "{\"code\":\"INVALID_CREDENTIALS\",\"message\":\"Nieprawidłowy e-mail, nick lub hasło albo konto nie zostało jeszcze potwierdzone.\"}");
                            }
                        })
                )
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies(sessionCookieName)
                        .logoutSuccessHandler((request, response, authentication) -> writeJson(
                                response,
                                200,
                                "{\"authenticated\":false}"
                        ))
                )
                .sessionManagement(session -> session
                        .sessionFixation(fixation -> fixation.changeSessionId())
                        .maximumSessions(-1)
                        .sessionRegistry(sessionRegistry)
                        .expiredSessionStrategy(event -> writeJson(
                                event.getResponse(),
                                401,
                                "{\"code\":\"SESSION_EXPIRED\",\"message\":\"Sesja wygas\u0142a. Zaloguj si\u0119 ponownie.\"}"
                        ))
                )
                .addFilterBefore(monitoringTokenFilter, AuthorizationFilter.class)
                .addFilterBefore(passwordChangeSessionFilter, AuthorizationFilter.class)
                .requestCache(cache -> cache.disable())
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, exception) -> writeJson(
                                response,
                                401,
                                "{\"code\":\"UNAUTHORIZED\",\"message\":\"Zaloguj się, aby uzyskać dostęp.\"}"
                        ))
                        .accessDeniedHandler((request, response, exception) -> writeJson(
                                response,
                                403,
                                "{\"code\":\"ACCESS_DENIED\",\"message\":\"Żądanie zostało odrzucone. Odśwież stronę i spróbuj ponownie.\"}"
                        ))
                );

        return http.build();
    }

    static CookieCsrfTokenRepository csrfTokenRepository(boolean secureCookies) {
        CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        repository.setCookiePath("/");
        repository.setCookieCustomizer(cookie -> cookie
                .secure(secureCookies)
                .httpOnly(false)
                .sameSite("Lax")
                .path("/")
        );
        return repository;
    }

    private static void clearAuthentication(
            jakarta.servlet.http.HttpServletRequest request,
            SessionRegistry sessionRegistry
    ) {
        SecurityContextHolder.clearContext();
        var session = request.getSession(false);
        if (session != null) {
            session.removeAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
            sessionRegistry.removeSessionInformation(session.getId());
        }
    }

    private static void writeJson(
            jakarta.servlet.http.HttpServletResponse response,
            int status,
            String json
    ) throws java.io.IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json");
        response.getWriter().write(json);
    }
}
