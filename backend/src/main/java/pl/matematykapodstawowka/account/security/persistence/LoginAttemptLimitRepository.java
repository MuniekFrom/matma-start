package pl.matematykapodstawowka.account.security.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface LoginAttemptLimitRepository extends JpaRepository<LoginAttemptLimitEntity, String> {

    @Modifying
    @Query("delete from LoginAttemptLimitEntity limit where limit.updatedAt < :cutoff")
    int deleteOlderThan(@Param("cutoff") Instant cutoff);
}
