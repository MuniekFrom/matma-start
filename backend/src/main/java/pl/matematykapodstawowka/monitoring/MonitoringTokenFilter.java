package pl.matematykapodstawowka.monitoring;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class MonitoringTokenFilter extends OncePerRequestFilter {

    private static final String PROMETHEUS_PATH = "/actuator/prometheus";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final int MINIMUM_TOKEN_LENGTH = 32;

    private final String monitoringToken;

    public MonitoringTokenFilter(@Value("${app.monitoring.token:}") String monitoringToken) {
        this.monitoringToken = monitoringToken == null ? "" : monitoringToken.trim();
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String expectedPath = request.getContextPath() + PROMETHEUS_PATH;
        String requestUri = request.getRequestURI();
        return !expectedPath.equals(requestUri) && !(expectedPath + "/").equals(requestUri);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        if (monitoringToken.length() < MINIMUM_TOKEN_LENGTH) {
            writeError(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE, "MONITORING_NOT_CONFIGURED");
            return;
        }

        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        String suppliedToken = authorization != null && authorization.startsWith(BEARER_PREFIX)
                ? authorization.substring(BEARER_PREFIX.length())
                : "";
        if (!constantTimeEquals(monitoringToken, suppliedToken)) {
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED, "INVALID_MONITORING_TOKEN");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private static boolean constantTimeEquals(String expected, String supplied) {
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                supplied.getBytes(StandardCharsets.UTF_8)
        );
    }

    private static void writeError(HttpServletResponse response, int status, String code) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"code\":\"" + code + "\"}");
    }
}
