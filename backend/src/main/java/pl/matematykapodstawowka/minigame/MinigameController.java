package pl.matematykapodstawowka.minigame;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/minigames")
public class MinigameController {
    private final MinigameService service;

    public MinigameController(MinigameService service) {
        this.service = service;
    }

    @GetMapping("/{gameId}/rounds")
    public List<MinigameQuestionBank.Round> rounds(@PathVariable String gameId,
                                                     @RequestParam(defaultValue = "") String exclude) {
        Set<String> excluded = Arrays.stream(exclude.split(",")).filter(id -> !id.isBlank())
                .limit(40).collect(Collectors.toSet());
        return MinigameQuestionBank.draw(gameId, excluded);
    }

    @PostMapping("/{gameId}/complete")
    public MinigameCompletionResponse complete(Authentication auth, @PathVariable String gameId,
                                                @RequestBody(required = false) MinigameCompletionRequest request) {
        return service.complete(auth, gameId, request == null ? null : request.answers());
    }

    public record MinigameCompletionRequest(List<String> answers) {}
}
