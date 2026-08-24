package pl.matematykapodstawowka.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.LinkedHashSet;
import java.util.Set;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private static final Set<String> LOCAL_DEVELOPMENT_ORIGINS = Set.of(
            "http://localhost:3000",
            "http://127.0.0.1:3000"
    );

    private final String frontendUrl;
    private final boolean allowLocalhost;

    public WebConfig(
            @Value("${app.frontend-url:http://localhost:3000}") String frontendUrl,
            @Value("${app.cors.allow-localhost:true}") boolean allowLocalhost
    ) {
        this.frontendUrl = frontendUrl;
        this.allowLocalhost = allowLocalhost;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        Set<String> origins = allowedOrigins();

        registry.addMapping("/api/**")
                .allowedOrigins(origins.toArray(String[]::new))
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true);
    }

    Set<String> allowedOrigins() {
        Set<String> origins = new LinkedHashSet<>();
        if (allowLocalhost) {
            origins.addAll(LOCAL_DEVELOPMENT_ORIGINS);
        }
        if (frontendUrl != null && !frontendUrl.isBlank()) {
            origins.add(frontendUrl.trim().replaceFirst("/+$", ""));
        }
        return origins;
    }
}
