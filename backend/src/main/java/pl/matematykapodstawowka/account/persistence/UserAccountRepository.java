package pl.matematykapodstawowka.account.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.List;

public interface UserAccountRepository extends JpaRepository<UserAccountEntity, Long> {

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from UserAccountEntity u where u.id = :id")
    Optional<UserAccountEntity> lockForDailyChallenge(@Param("id") Long id);

    String SECURITY_PRINCIPAL_PREFIX = "user:";

    static String securityPrincipal(Long userId) {
        return SECURITY_PRINCIPAL_PREFIX + userId;
    }

    default Optional<UserAccountEntity> findBySecurityPrincipal(String principal) {
        if (principal == null || !principal.startsWith(SECURITY_PRINCIPAL_PREFIX)) return Optional.empty();
        try {
            return findById(Long.parseLong(principal.substring(SECURITY_PRINCIPAL_PREFIX.length())));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    Optional<UserAccountEntity> findByEmailIgnoreCase(String email);

    Optional<UserAccountEntity> findByNicknameIgnoreCase(String nickname);

    List<UserAccountEntity> findAllByEmailIgnoreCaseOrGuardianEmailIgnoreCase(String email, String guardianEmail);

    Optional<UserAccountEntity> findByEmailIgnoreCaseOrNicknameIgnoreCase(String email, String nickname);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByNicknameIgnoreCase(String nickname);

    long countByEnabledTrue();

    long countByRole(UserRole role);

    long countByRoleAndEnabledTrue(UserRole role);

    @Modifying
    @Query("""
            delete from UserAccountEntity user
            where user.emailVerified = false
              and user.role <> :protectedRole
              and user.createdAt < :cutoff
            """)
    int deleteUnverifiedCreatedBefore(
            @Param("cutoff") Instant cutoff,
            @Param("protectedRole") UserRole protectedRole
    );

    @Query("""
            select user from UserAccountEntity user
            where (
                :query = ''
                or lower(user.email) like lower(concat('%', :query, '%'))
                or lower(user.guardianEmail) like lower(concat('%', :query, '%'))
                or lower(user.nickname) like lower(concat('%', :query, '%'))
            )
            and (:role is null or user.role = :role)
            """)
    Page<UserAccountEntity> searchForAdministration(
            @Param("query") String query,
            @Param("role") UserRole role,
            Pageable pageable
    );
}
