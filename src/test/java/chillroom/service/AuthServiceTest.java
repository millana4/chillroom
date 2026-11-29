package chillroom.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import chillroom.dto.AuthRequest;
import chillroom.dto.AuthResponse;
import chillroom.entity.User;
import chillroom.exception.UserAlreadyExistsException;
import chillroom.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    void registerSavesUserWithEncodedPassword() {
        when(userRepository.existsByUsername("anna")).thenReturn(false);
        when(passwordEncoder.encode("123456")).thenReturn("hash");

        authService.register(new AuthRequest("anna", "123456"));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getUsername()).isEqualTo("anna");
        assertThat(captor.getValue().getPassword()).isEqualTo("hash");
    }

    @Test
    void registerThrowsWhenUsernameTaken() {
        when(userRepository.existsByUsername("anna")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new AuthRequest("anna", "123456")))
                .isInstanceOf(UserAlreadyExistsException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void loginReturnsTokenForValidCredentials() {
        User user = new User();
        user.setUsername("anna");
        user.setPassword("hash");
        when(userRepository.findByUsername("anna")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("123456", "hash")).thenReturn(true);
        when(jwtService.generateToken("anna")).thenReturn("token");

        AuthResponse response = authService.login(new AuthRequest("anna", "123456"));

        assertThat(response.token()).isEqualTo("token");
    }

    @Test
    void loginThrowsForWrongPassword() {
        User user = new User();
        user.setUsername("anna");
        user.setPassword("hash");
        when(userRepository.findByUsername("anna")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new AuthRequest("anna", "wrong")))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void loginThrowsForUnknownUser() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new AuthRequest("ghost", "123456")))
                .isInstanceOf(BadCredentialsException.class);
    }
}