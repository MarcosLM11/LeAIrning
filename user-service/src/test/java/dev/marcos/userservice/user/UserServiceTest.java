package dev.marcos.userservice.user;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository repository;

    @InjectMocks
    private UserService service;

    private final UUID id = UUID.randomUUID();

    @Test
    void listsUsers() {
        var pageable = PageRequest.of(0, 10);
        var page = new PageImpl<>(List.of(new User()));
        when(repository.findAll(pageable)).thenReturn(page);

        assertSame(page, service.getUsers(pageable));
    }

    @Test
    void getsUserById() {
        var user = new User();
        when(repository.findById(id)).thenReturn(Optional.of(user));

        assertSame(user, service.getUser(id).orElseThrow());
    }

    @Test
    void createsUser() {
        var user = new User();
        when(repository.save(user)).thenReturn(user);

        assertSame(user, service.createUser(user));
    }

    @Test
    void updatesEditableFieldsAndKeepsId() {
        var existing = User.builder().id(id).subject("sub").username("old").email("old@example.com").build();
        var changes = User.builder().subject("sub").username("ana").email("ana@example.com").pictureUrl("pic").build();
        when(repository.findById(id)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        var updated = service.updateUser(id, changes).orElseThrow();

        assertEquals(id, updated.getId());
        assertEquals("sub", updated.getSubject());
        assertEquals("ana", updated.getUsername());
        assertEquals("ana@example.com", updated.getEmail());
        assertEquals("pic", updated.getPictureUrl());
    }

    @Test
    void keepsIdentityWhenSomeoneElseUpdates() {
        var existing = User.builder().id(id).subject("sub").username("old").email("old@example.com").build();
        var changes = User.builder().subject("admin").username("root").email("root@example.com").pictureUrl("pic").build();
        when(repository.findById(id)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        var updated = service.updateUser(id, changes).orElseThrow();

        assertEquals("old", updated.getUsername());
        assertEquals("old@example.com", updated.getEmail());
        assertEquals("pic", updated.getPictureUrl());
    }

    @Test
    void doesNotSaveWhenUpdatingMissingUser() {
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertTrue(service.updateUser(id, new User()).isEmpty());
        verify(repository, never()).save(any(User.class));
    }

    @Test
    void deletesUser() {
        service.deleteUser(id);

        verify(repository).deleteById(id);
    }
}
