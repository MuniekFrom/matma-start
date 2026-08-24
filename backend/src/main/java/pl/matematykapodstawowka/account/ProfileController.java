package pl.matematykapodstawowka.account;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final AccountService accountService;
    private final AccountPrivacyService privacyService;
    private final ObjectMapper objectMapper;

    public ProfileController(AccountService accountService, AccountPrivacyService privacyService, ObjectMapper objectMapper) {
        this.accountService = accountService;
        this.privacyService = privacyService;
        this.objectMapper = objectMapper;
    }

    @GetMapping
    public UserResponse profile(Authentication authentication) {
        return accountService.currentUser(authentication);
    }

    @PatchMapping
    public UserResponse update(
            Authentication authentication,
            @Valid @RequestBody ProfileUpdateRequest request
    ) {
        return accountService.updateProfile(authentication, request);
    }

    @PatchMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(
            Authentication authentication,
            @Valid @RequestBody PasswordChangeRequest request
    ) {
        accountService.changePassword(authentication, request);
    }

    @GetMapping("/data-export")
    public ResponseEntity<byte[]> exportData(Authentication authentication) throws Exception {
        byte[] body = objectMapper.writerWithDefaultPrettyPrinter()
                .writeValueAsString(privacyService.exportData(authentication))
                .getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=matma-start-moje-dane.json")
                .body(body);
    }

    @DeleteMapping("/account")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAccount(
            Authentication authentication,
            @Valid @RequestBody AccountDeletionRequest request,
            HttpServletRequest servletRequest
    ) {
        privacyService.deleteAccount(authentication, request);
        SecurityContextHolder.clearContext();
        var session = servletRequest.getSession(false);
        if (session != null) session.invalidate();
    }
}
