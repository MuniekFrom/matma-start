package pl.matematykapodstawowka.account.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import pl.matematykapodstawowka.monitoring.ApplicationMonitoringService;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminSessionService {

    private final SessionRegistry sessionRegistry;
    private final ApplicationMonitoringService monitoring;
    private final int maximumSessions;

    public AdminSessionService(
            SessionRegistry sessionRegistry,
            ApplicationMonitoringService monitoring,
            @Value("${app.security.admin-max-sessions:1}") int maximumSessions
    ) {
        this.sessionRegistry = sessionRegistry;
        this.monitoring = monitoring;
        this.maximumSessions = Math.max(1, maximumSessions);
    }

    public synchronized void registerSession(String sessionId, UserDetails administrator) {
        List<SessionInformation> activeSessions = activeSessions(administrator.getUsername());
        activeSessions.sort(Comparator.comparing(SessionInformation::getLastRequest));

        int sessionsToExpire = Math.max(0, activeSessions.size() - maximumSessions + 1);
        for (int index = 0; index < sessionsToExpire; index++) {
            activeSessions.get(index).expireNow();
        }

        sessionRegistry.registerNewSession(sessionId, administrator);
        monitoring.adminSessionsExpired(sessionsToExpire);
    }

    private List<SessionInformation> activeSessions(String securityPrincipal) {
        Map<String, SessionInformation> sessionsById = new LinkedHashMap<>();
        for (Object principal : sessionRegistry.getAllPrincipals()) {
            if (principal instanceof UserDetails details
                    && details.getUsername().equalsIgnoreCase(securityPrincipal)) {
                for (SessionInformation session : sessionRegistry.getAllSessions(principal, false)) {
                    sessionsById.put(session.getSessionId(), session);
                }
            }
        }
        return new ArrayList<>(sessionsById.values());
    }
}
