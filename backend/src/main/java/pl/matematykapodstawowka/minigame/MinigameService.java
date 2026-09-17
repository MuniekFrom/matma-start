package pl.matematykapodstawowka.minigame;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.account.AccountService;
import pl.matematykapodstawowka.minigame.persistence.MinigameCompletionEntity;
import pl.matematykapodstawowka.minigame.persistence.MinigameCompletionRepository;

import java.util.List;

@Service
public class MinigameService {
    private final AccountService accounts;
    private final MinigameCompletionRepository completions;

    public MinigameService(AccountService accounts, MinigameCompletionRepository completions) {
        this.accounts = accounts;
        this.completions = completions;
    }

    @Transactional
    public MinigameCompletionResponse complete(Authentication auth, String gameId, List<String> answers) {
        MinigameProof.verify(gameId, answers);
        var user = accounts.requireCurrentUser(auth);
        boolean already = completions.existsByUser_IdAndGameId(user.getId(), gameId);
        if (!already) {
            completions.save(new MinigameCompletionEntity(user, gameId));
        }
        return new MinigameCompletionResponse(gameId, !already, completions.countByUser_Id(user.getId()));
    }
}
