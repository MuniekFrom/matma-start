package pl.matematykapodstawowka.account.security.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.matematykapodstawowka.account.security.SecurityTokenType;

import java.time.Instant;
import java.util.Optional;

public interface AccountSecurityTokenRepository extends JpaRepository<AccountSecurityTokenEntity, Long> {

    Optional<AccountSecurityTokenEntity> findByTokenHashAndTokenType(String tokenHash, SecurityTokenType tokenType);

    Optional<AccountSecurityTokenEntity> findByPublicIdAndTokenType(String publicId, SecurityTokenType tokenType);

    Optional<AccountSecurityTokenEntity> findTopByUser_IdAndTokenTypeOrderByCreatedAtDesc(Long userId, SecurityTokenType tokenType);

    @Modifying
    @Query("""
            delete from AccountSecurityTokenEntity token
            where token.expiresAt <= :now
               or token.consumedAt is not null
            """)
    int deleteUnusable(@Param("now") Instant now);

    @Modifying
    @Query("""
            update AccountSecurityTokenEntity token
            set token.consumedAt = :now
            where token.user.id = :userId
              and token.tokenType = :type
              and token.consumedAt is null
            """)
    int consumeActiveTokens(@Param("userId") Long userId, @Param("type") SecurityTokenType type, @Param("now") Instant now);
}
