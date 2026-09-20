package pl.matematykapodstawowka.matura;

import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/matura/progress")
public class MaturaProgressController {
    private final MaturaProgressService service;

    public MaturaProgressController(MaturaProgressService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<MaturaProgressResponse> get(Authentication authentication) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.get(authentication));
    }

    @PutMapping
    public ResponseEntity<MaturaProgressResponse> save(Authentication authentication,
                                                        @Valid @RequestBody MaturaProgressRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.save(authentication, request));
    }
}
