package dev.marcos.userservice;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Builder;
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
            @NotBlank String username,
            @NotBlank String password,
            @NotBlank @Email String email,
            String pictureUrl
    ) {
        public static User toUser(UserRequest request) {
            return User.builder()
                    .id(null)
                    .username(request.username())
                    .password(request.password())
                    .email(request.email())
                    .pictureUrl(request.pictureUrl())
                    .createdAt(null)
                    .updatedAt(null)
                    .build();
        }
    }
}