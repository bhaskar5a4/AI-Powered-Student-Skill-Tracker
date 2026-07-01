package com.skilltrack.service;

import com.skilltrack.entity.User;
import com.skilltrack.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;

    public Optional<User> authenticate(String email, String password) {
        return userRepository.findByEmail(email.trim())
                .filter(u -> u.getPassword().equals(password) && u.isEnabled());
    }
}
