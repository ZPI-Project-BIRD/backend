package zpi.project_bird.backend.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class UserServiceTests {
    @Mock UserRepository users;
    @Mock PasswordEncoder passwords;
    @InjectMocks UserService service;

    @Test
    void wrongCurrentPasswordLeavesCredentialsUnchanged() {
        when(users.findPasswordHash("viewer")).thenReturn(Optional.of("old-hash"));

        var error = assertThrows(ResponseStatusException.class,
            () -> service.updatePassword("viewer", "wrong", "replacement"));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(users).findPasswordHash("viewer");
        verifyNoMoreInteractions(users);
    }

    @Test
    void validPasswordChangeStoresTheEncodedPassword() {
        when(users.findPasswordHash("viewer")).thenReturn(Optional.of("old-hash"));
        when(passwords.matches("current", "old-hash")).thenReturn(true);
        when(passwords.encode("replacement")).thenReturn("new-hash");
        when(users.updatePassword("viewer", "new-hash")).thenReturn(true);

        service.updatePassword("viewer", "current", "replacement");

        verify(users).updatePassword("viewer", "new-hash");
    }
}
