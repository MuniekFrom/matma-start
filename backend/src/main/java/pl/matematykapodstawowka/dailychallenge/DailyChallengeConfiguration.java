package pl.matematykapodstawowka.dailychallenge;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.time.Clock;
@Configuration
public class DailyChallengeConfiguration {
    @Bean public Clock dailyChallengeClock() { return Clock.systemUTC(); }
}
