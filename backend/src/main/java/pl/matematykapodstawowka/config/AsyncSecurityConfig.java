package pl.matematykapodstawowka.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Configuration
@EnableAsync
public class AsyncSecurityConfig {

    @Bean(name = "passwordResetExecutor")
    public Executor passwordResetExecutor(
            @Value("${app.security.password-reset-executor.core-pool-size:1}") int corePoolSize,
            @Value("${app.security.password-reset-executor.max-pool-size:2}") int maxPoolSize,
            @Value("${app.security.password-reset-executor.queue-capacity:200}") int queueCapacity
    ) {
        if (corePoolSize < 1 || maxPoolSize < corePoolSize || queueCapacity < 1) {
            throw new IllegalArgumentException("Nieprawidłowa konfiguracja kolejki resetowania hasła");
        }

        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(corePoolSize);
        executor.setMaxPoolSize(maxPoolSize);
        executor.setQueueCapacity(queueCapacity);
        executor.setThreadNamePrefix("password-reset-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(10);
        executor.initialize();
        return executor;
    }
}
