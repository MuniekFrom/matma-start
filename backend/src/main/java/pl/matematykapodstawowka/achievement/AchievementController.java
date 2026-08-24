package pl.matematykapodstawowka.achievement;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/achievements")
public class AchievementController {

    private final AchievementService achievementService;

    public AchievementController(AchievementService achievementService) {
        this.achievementService = achievementService;
    }

    @GetMapping
    public AchievementCollectionResponse collection(Authentication authentication) {
        return achievementService.collection(authentication);
    }

    @PutMapping("/showcase")
    public AchievementCollectionResponse updateShowcase(
            Authentication authentication,
            @Valid @RequestBody AchievementShowcaseRequest request
    ) {
        return achievementService.updateShowcase(authentication, request);
    }
}
