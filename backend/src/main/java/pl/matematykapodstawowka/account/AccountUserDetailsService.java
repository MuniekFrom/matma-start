package pl.matematykapodstawowka.account;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.account.persistence.UserAccountRepository;

@Service
public class AccountUserDetailsService implements UserDetailsService {

    private final UserAccountRepository userAccountRepository;
    private final boolean requireEmailVerification;

    public AccountUserDetailsService(
            UserAccountRepository userAccountRepository,
            @Value("${app.security.require-email-verification:true}") boolean requireEmailVerification
    ) {
        this.userAccountRepository = userAccountRepository;
        this.requireEmailVerification = requireEmailVerification;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
        UserAccountEntity user = userAccountRepository.findByNicknameIgnoreCase(identifier)
                .or(() -> userAccountRepository.findByEmailIgnoreCase(identifier))
                .orElseThrow(() -> new UsernameNotFoundException("Nieprawidłowy e-mail, nick lub hasło."));

        return User.withUsername(UserAccountRepository.securityPrincipal(user.getId()))
                .password(user.getPasswordHash())
                .authorities("ROLE_" + user.getRole().name())
                .disabled(!user.isEnabled()
                        || !user.isRegistrationApproved()
                        || (requireEmailVerification && !user.isEmailVerified()))
                .build();
    }
}
