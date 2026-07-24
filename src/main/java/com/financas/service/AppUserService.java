package com.financas.service;

import com.financas.domain.AppUser;
import com.financas.exception.BadRequestException;
import com.financas.exception.ResourceNotFoundException;
import com.financas.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AppUserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AppUserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public AppUser register(String username, String password, String role) {
        if (userRepository.existsByUsername(username)) {
            throw new BadRequestException("Usuário já cadastrado.");
        }
        var encoded = passwordEncoder.encode(password);
        return userRepository.save(new AppUser(username, encoded, role == null || role.isBlank() ? "USER" : role.toUpperCase()));
    }

    public AppUser findByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado."));
    }
}
