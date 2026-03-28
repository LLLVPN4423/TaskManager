package com.university.taskmanagement.service;

import com.university.taskmanagement.model.User;
import com.university.taskmanagement.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Captor
    private ArgumentCaptor<User> userCaptor;

    @AfterEach
    void tearDown() {
        // no-op (kept for symmetry if we add SecurityContext handling later)
    }

    @Test
    void register_shouldEncryptPassword_andSaveUser() {
        String username = "john";
        String rawPassword = "raw-pass";
        String fullName = "John Doe";
        String encodedPassword = "encoded-pass";

        when(userRepository.existsByUsername(username)).thenReturn(false);
        when(passwordEncoder.encode(rawPassword)).thenReturn(encodedPassword);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User created = userService.register(username, rawPassword, fullName);

        verify(userRepository).existsByUsername(username);
        verify(passwordEncoder).encode(rawPassword);
        verify(userRepository).save(userCaptor.capture());

        User saved = userCaptor.getValue();
        assertEquals(username, saved.getUsername());
        assertEquals(fullName, saved.getFullName());
        assertEquals(encodedPassword, saved.getPassword());
        assertEquals(User.Role.ROLE_USER, saved.getRole());

        assertNotNull(created);
        assertEquals(encodedPassword, created.getPassword());
    }
}

