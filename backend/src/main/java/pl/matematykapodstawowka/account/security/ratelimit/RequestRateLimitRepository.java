package pl.matematykapodstawowka.account.security.ratelimit;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.time.Instant;

public interface RequestRateLimitRepository extends JpaRepository<RequestRateLimitEntity, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select limit from RequestRateLimitEntity limit where limit.limitKeyHash = :keyHash")
    Optional<RequestRateLimitEntity> findByIdForUpdate(@Param("keyHash") String keyHash);

    @Modifying
    @Query("delete from RequestRateLimitEntity limit where limit.updatedAt < :cutoff")
    int deleteOlderThan(@Param("cutoff") Instant cutoff);
}
