package pl.matematykapodstawowka.mistakebook;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/mistake-notebook")
public class MistakeNotebookController {

    private final MistakeNotebookService service;

    public MistakeNotebookController(MistakeNotebookService service) {
        this.service = service;
    }

    @GetMapping
    public MistakeNotebookResponse getNotebook(
            Authentication authentication,
            @RequestParam(defaultValue = "ACTIVE") String status,
            @RequestParam(required = false) Integer gradeNumber
    ) {
        return service.getNotebook(authentication, status, gradeNumber);
    }

    @PostMapping("/{entryId}/resolve")
    public ResponseEntity<Void> resolve(
            Authentication authentication,
            @PathVariable long entryId,
            @RequestBody(required = false) ResolveMistakeRequest request
    ) {
        service.resolve(authentication, entryId, request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{entryId}/reopen")
    public ResponseEntity<Void> reopen(Authentication authentication, @PathVariable long entryId) {
        service.reopen(authentication, entryId);
        return ResponseEntity.noContent().build();
    }
}
