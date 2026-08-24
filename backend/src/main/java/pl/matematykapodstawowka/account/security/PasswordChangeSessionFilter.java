package pl.matematykapodstawowka.account.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import pl.matematykapodstawowka.account.persistence.UserAccountRepository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
public class PasswordChangeSessionFilter extends OncePerRequestFilter {

    public static final String SESSION_PASSWORD_FINGERPRINT = PasswordChangeSessionFilter.class.getName() + ".PASSWORD_FINGERPRINT";

    private final UserAccountRepository userRepository;

    public PasswordChangeSessionFilter(UserAccountRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null
                && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof UserDetails details
                && passwordChangedSinceLogin(request, details)) {
            SecurityContextHolder.clearContext();
            var session = request.getSession(false);
            if (session != null) session.invalidate();
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentType("application/json");
            response.getWriter().write("{\"code\":\"SESSION_EXPIRED\",\"message\":\"Has\u0142o konta zosta\u0142o zmienione. Zaloguj si\u0119 ponownie.\"}");
            return;
        }
        filterChain.doFilter(request, response);
    }

    private boolean passwordChangedSinceLogin(HttpServletRequest request, UserDetails details) {
        var session = request.getSession(false);
        if (session == null) return true;
        return userRepository.findBySecurityPrincipal(details.getUsername())
                .map(user -> {
                    Object fingerprint = session.getAttribute(SESSION_PASSWORD_FINGERPRINT);
                    if (fingerprint == null) {
                        session.setAttribute(SESSION_PASSWORD_FINGERPRINT, user.getPasswordHash());
                        return false;
                    }
                    return !user.getPasswordHash().equals(fingerprint);
                })
                .orElse(true);
    }
}
