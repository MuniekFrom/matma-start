package pl.matematykapodstawowka.matura;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.account.AccountService;
import pl.matematykapodstawowka.matura.persistence.MaturaProgressEntity;
import pl.matematykapodstawowka.matura.persistence.MaturaProgressRepository;

import java.time.Instant;

@Service
public class MaturaProgressService {
    private final AccountService accounts;
    private final MaturaProgressRepository progress;

    public MaturaProgressService(AccountService accounts, MaturaProgressRepository progress) {
        this.accounts = accounts;
        this.progress = progress;
    }

    @Transactional(readOnly = true)
    public MaturaProgressResponse get(Authentication authentication) {
        var user = accounts.requireCurrentUser(authentication);
        return progress.findByUser_Id(user.getId())
                .map(item -> new MaturaProgressResponse(item.getStateJson(), item.getUpdatedAt()))
                .orElseGet(() -> new MaturaProgressResponse("{}", Instant.EPOCH));
    }

    @Transactional
    public MaturaProgressResponse save(Authentication authentication, MaturaProgressRequest request) {
        var user = accounts.requireCurrentUser(authentication);
        var item = progress.findByUser_Id(user.getId())
                .orElseGet(() -> new MaturaProgressEntity(user, request.stateJson()));
        item.update(request.stateJson());
        var saved = progress.save(item);
        return new MaturaProgressResponse(saved.getStateJson(), saved.getUpdatedAt());
    }
}
