package com.fintech.user.domain.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fintech.user.adapter.outbound.kafka.UserCreatedEvent;
import com.fintech.user.adapter.outbound.kafka.UserUpdatedEvent;
import com.fintech.user.domain.model.Role;
import com.fintech.user.domain.model.RoleName;
import com.fintech.user.domain.model.User;
import com.fintech.user.domain.model.UserStatus;
import com.fintech.user.domain.port.inbound.UserServicePort;
import com.fintech.user.domain.port.outbound.RoleRepositoryPort;
import com.fintech.user.domain.port.outbound.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserServicePort {

    private final UserRepositoryPort userRepositoryPort;
    private final RoleRepositoryPort roleRepositoryPort;
    private final PasswordEncoder passwordEncoder;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public User createUser(User user) {
        if (userRepositoryPort.existsByEmail(user.getEmail())) {
            throw new IllegalArgumentException("Email already exists");
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setStatus(UserStatus.ACTIVE);
        
        Role defaultRole = roleRepositoryPort.findByName(RoleName.ROLE_USER)
                .orElseThrow(() -> new IllegalStateException("Default role not found"));
        user.setRoles(Collections.singleton(defaultRole));

        User savedUser = userRepositoryPort.save(user);
        publish("user.created", savedUser.getId().toString(), new UserCreatedEvent(savedUser));
        return savedUser;
    }

    @Override
    @Transactional(readOnly = true)
    public User getUserById(UUID id) {
        return userRepositoryPort.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public User getUserByEmail(String email) {
        return userRepositoryPort.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }

    @Override
    @Transactional
    public User updateUser(UUID id, User user) {
        User existingUser = getUserById(id);
        if (user.getFirstName() != null) existingUser.setFirstName(user.getFirstName());
        if (user.getLastName() != null) existingUser.setLastName(user.getLastName());
        if (user.getPhone() != null) existingUser.setPhone(user.getPhone());
        
        User updatedUser = userRepositoryPort.save(existingUser);
        publish("user.updated", updatedUser.getId().toString(), new UserUpdatedEvent(updatedUser));
        return updatedUser;
    }

    @Override
    @Transactional
    public void deleteUser(UUID id) {
        User user = getUserById(id);
        user.setStatus(UserStatus.DELETED);
        userRepositoryPort.save(user);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<User> listUsers(Pageable pageable) {
        return userRepositoryPort.findAll(pageable);
    }

    @Override
    @Transactional
    public void changePassword(UUID id, String oldPassword, String newPassword) {
        User user = getUserById(id);
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new IllegalArgumentException("Invalid old password");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepositoryPort.save(user);
    }

    @Override
    @Transactional
    public void updateStatus(UUID id, UserStatus status) {
        User user = getUserById(id);
        user.setStatus(status);
        userRepositoryPort.save(user);
    }

    private void publish(String topic, String key, Object event) {
        try {
            kafkaTemplate.send(topic, key, objectMapper.writeValueAsString(event));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize domain event", exception);
        }
    }
}
