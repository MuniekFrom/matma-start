package pl.matematykapodstawowka.admin;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.account.AccountService;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.account.persistence.UserAccountRepository;
import pl.matematykapodstawowka.account.persistence.UserRole;
import pl.matematykapodstawowka.common.error.ConflictException;
import pl.matematykapodstawowka.common.error.ResourceNotFoundException;
import pl.matematykapodstawowka.curriculum.persistence.GradeRepository;

@Service
public class AdminUserService {

    private final UserAccountRepository userAccountRepository;
    private final GradeRepository gradeRepository;
    private final AccountService accountService;

    public AdminUserService(
            UserAccountRepository userAccountRepository,
            GradeRepository gradeRepository,
            AccountService accountService
    ) {
        this.userAccountRepository = userAccountRepository;
        this.gradeRepository = gradeRepository;
        this.accountService = accountService;
    }

    @Transactional(readOnly = true)
    public AdminUsersResponse findUsers(String query, UserRole role, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 100));
        String safeQuery = query == null ? "" : query.trim();
        Page<UserAccountEntity> users = userAccountRepository.searchForAdministration(
                safeQuery,
                role,
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"))
        );

        return new AdminUsersResponse(
                users.getContent().stream().map(AdminUserResponse::from).toList(),
                users.getNumber(),
                users.getSize(),
                users.getTotalElements(),
                users.getTotalPages()
        );
    }

    @Transactional(readOnly = true)
    public AdminOverviewResponse overview() {
        return new AdminOverviewResponse(
                userAccountRepository.count(),
                userAccountRepository.countByEnabledTrue(),
                userAccountRepository.countByRole(UserRole.STUDENT),
                userAccountRepository.countByRole(UserRole.ADMIN),
                userAccountRepository.countByRole(UserRole.PARENT),
                userAccountRepository.countByRole(UserRole.TUTOR)
        );
    }

    @Transactional
    public AdminUserResponse updateUser(
            Authentication authentication,
            Long userId,
            AdminUserUpdateRequest request
    ) {
        UserAccountEntity administrator = accountService.requireCurrentUser(authentication);
        UserAccountEntity target = requireUser(userId);

        if (request.gradeNumber() != null && !gradeRepository.existsById(request.gradeNumber())) {
            throw new ResourceNotFoundException("Nie znaleziono wybranej klasy.");
        }
        if (administrator.getId().equals(target.getId())
                && (request.role() != UserRole.ADMIN || !request.enabled())) {
            throw new ConflictException("Nie możesz odebrać sobie roli administratora ani zablokować własnego konta.");
        }
        protectLastActiveAdmin(target, request.role(), request.enabled());

        target.updateAdministration(request.role(), request.gradeNumber(), request.enabled());
        return AdminUserResponse.from(target);
    }

    @Transactional
    public void deleteUser(Authentication authentication, Long userId) {
        UserAccountEntity administrator = accountService.requireCurrentUser(authentication);
        UserAccountEntity target = requireUser(userId);

        if (administrator.getId().equals(target.getId())) {
            throw new ConflictException("Nie możesz usunąć własnego konta administratora.");
        }
        if (target.getRole() == UserRole.ADMIN
                && target.isEnabled()
                && userAccountRepository.countByRoleAndEnabledTrue(UserRole.ADMIN) <= 1) {
            throw new ConflictException("Nie można usunąć ostatniego aktywnego administratora.");
        }

        userAccountRepository.delete(target);
    }

    private UserAccountEntity requireUser(Long userId) {
        return userAccountRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Nie znaleziono użytkownika: " + userId));
    }

    private void protectLastActiveAdmin(UserAccountEntity target, UserRole newRole, boolean enabled) {
        boolean removesActiveAdmin = target.getRole() == UserRole.ADMIN
                && target.isEnabled()
                && (newRole != UserRole.ADMIN || !enabled);
        if (removesActiveAdmin && userAccountRepository.countByRoleAndEnabledTrue(UserRole.ADMIN) <= 1) {
            throw new ConflictException("Musi pozostać co najmniej jeden aktywny administrator.");
        }
    }
}
