package dev.marcos.userservice.user;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository repository;

    public Page<User> getUsers(Pageable pageable) {
        return repository.findAll(pageable);
    }

    public Optional<User> getUser(UUID id) {
        return repository.findById(id);
    }

    public Optional<User> getUserBySubject(String subject) {
        return repository.findBySubject(subject);
    }

    public User createUser(User user) {
        return repository.save(user);
    }

    public Optional<User> updateUser(UUID id, User changes) {
        return repository.findById(id).map(user -> {
            // Only the owner's token can refresh the identity; an admin's token describes someone else.
            if (changes.getSubject() != null && changes.getSubject().equals(user.getSubject())) {
                user.setUsername(changes.getUsername());
                user.setEmail(changes.getEmail());
            }
            user.setPictureUrl(changes.getPictureUrl());
            return repository.save(user);
        });
    }

    public void deleteUser(UUID id) {
        repository.deleteById(id);
    }
}
