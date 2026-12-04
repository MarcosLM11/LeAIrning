package dev.marcos.userservice.user;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.ResponseEntity;
import dev.marcos.userservice.user.UserDTOs.UserRequest;
import dev.marcos.userservice.user.UserDTOs.UserResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private static final String OWNER_OR_ADMIN = "hasRole('admin') or @profileAccess.isOwner(#id, authentication.name)";

    private final UserService service;

    @GetMapping
    @PreAuthorize("hasRole('admin')")
    public ResponseEntity<Page<UserResponse>> getUsers(Pageable pageable) {
        return ResponseEntity.ok(
                service.getUsers(pageable).map(UserResponse::toResponse)
        );
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getOwnUser(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.of(service.getUserBySubject(jwt.getSubject()).map(UserResponse::toResponse));
    }

    @GetMapping("/{id}")
    @PreAuthorize(OWNER_OR_ADMIN)
    public ResponseEntity<UserResponse> getUser(@PathVariable UUID id) {
        return ResponseEntity.of(service.getUser(id).map(UserResponse::toResponse));
    }

    @PostMapping
    public ResponseEntity<UserResponse> createUser(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UserRequest request) {
        var profile = UserRequest.toUser(request, jwt);
        if (profile.getUsername() == null || profile.getEmail() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The token has no username or email");
        }
        var user = service.createUser(profile);
        return ResponseEntity.status(HttpStatus.CREATED).body(UserResponse.toResponse(user));
    }

    @PutMapping("/{id}")
    @PreAuthorize(OWNER_OR_ADMIN)
    public ResponseEntity<UserResponse> updateUser(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody UserRequest request) {
        return ResponseEntity.of(
                service.updateUser(id, UserRequest.toUser(request, jwt)).map(UserResponse::toResponse)
        );
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(OWNER_OR_ADMIN)
    public ResponseEntity<Void> deleteUser(@PathVariable UUID id) {
        service.deleteUser(id);
        return ResponseEntity.noContent().build();
    }
}
