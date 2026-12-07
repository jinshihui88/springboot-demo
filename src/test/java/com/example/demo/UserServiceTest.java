package com.example.demo;

import com.example.demo.entity.User;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.UserRepository;
import com.example.demo.service.impl.UserServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserServiceImpl userService;

    @Test
    void getByIdShouldReturnUserWhenExists() {
        User user = new User();
        user.setId(1L);
        user.setUsername("zhangsan");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        User result = userService.getById(1L);

        assertEquals("zhangsan", result.getUsername());
        verify(userRepository).findById(1L);
    }

    @Test
    void getByIdShouldThrowWhenUserNotExists() {
        when(userRepository.findById(100L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.getById(100L));
    }

    @Test
    void deleteShouldThrowWhenUserNotExists() {
        when(userRepository.existsById(100L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> userService.delete(100L));
    }
}
