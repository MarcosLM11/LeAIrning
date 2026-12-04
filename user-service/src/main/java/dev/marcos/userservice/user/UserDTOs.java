package dev.marcos.userservice.user;

import jakarta.validation.constraints.Size;
import lombok.Builder;
import org.springframework.security.oauth2.jwt.Jwt;
import java.time.Instant;
import java.util.UUID;

public class UserDTOs {

    @Builder
    public record UserResponse(
            UUID id,
            String username,
            String email,
            String pictureUrl,
            Instant createdAt
    ) {
        public static UserResponse toResponse(User user) {
            return UserResponse.builder()
                    .id(user.getId())
                    .username(user.getUsername())
                    .email(user.getEmail())
                    .pictureUrl(user.getPictureUrl())
                    .createdAt(user.getCreatedAt())
                    .build();
        }
    }

    public record UserRequest(
            @Size(max = 255) String pictureUrl
    ) {
        public static User toUser(UserRequest request, Jwt jwt) {
            return User.builder()
                    .subject(jwt.getSubject())
                    .username(jwt.getClaimAsString("preferred_username"))
                    .email(jwt.getClaimAsString("email"))
                    .pictureUrl(request.pictureUrl())
                    .build();
        }
    }
}
