package dev.marcos.userservice.security;

import dev.marcos.userservice.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.UUID;

@Component("profileAccess")
@RequiredArgsConstructor
public class ProfileAccess {

    private final UserService service;

    public boolean isOwner(UUID profileId, String subject) {
        return service.getUser(profileId)
                .map(user -> subject.equals(user.getSubject()))
                .orElse(false);
    }
}
