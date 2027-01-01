package com.codewalnut.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

class LoginControllerTest {
    private final UserRepository users = mock(UserRepository.class);
    private final TokenService tokens = mock(TokenService.class);
    private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder();
    private final LoginController controller = new LoginController(users, passwords, tokens);
    private UserAccount account;

    @BeforeEach
    void setup() {
        account = new UserAccount("viewer", passwords.encode("test-password"), "VIEWER");
        when(users.findById("viewer")).thenReturn(Optional.of(account));
    }

    @Test
    void validPasswordIssuesTokenWithStoredRole() {
        when(tokens.issue(account)).thenReturn("test-token");
        var response = controller.login(new LoginController.LoginRequest("viewer", "test-password"));
        assertThat(response.accessToken()).isEqualTo("test-token");
        assertThat(response.role()).isEqualTo("VIEWER");
        verify(tokens).issue(account);
    }

    @Test
    void wrongPasswordIsUnauthorizedAndDoesNotIssueToken() {
        assertUnauthorized("viewer", "wrong-password");
    }

    @Test
    void unknownUserIsUnauthorizedAndDoesNotIssueToken() {
        when(users.findById("unknown")).thenReturn(Optional.empty());
        assertUnauthorized("unknown", "test-password");
    }

    private void assertUnauthorized(String username, String password) {
        assertThatThrownBy(() -> controller.login(new LoginController.LoginRequest(username, password)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED));
        verifyNoInteractions(tokens);
    }
}
