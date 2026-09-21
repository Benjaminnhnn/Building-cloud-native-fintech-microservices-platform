package com.fintech.user.domain.port.inbound;

import com.fintech.user.domain.model.User;
import com.fintech.user.domain.model.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface UserServicePort {
    User createUser(User user);
    User getUserById(UUID id);
    User getUserByEmail(String email);
    User updateUser(UUID id, User user);
    void deleteUser(UUID id);
    Page<User> listUsers(Pageable pageable);
    void changePassword(UUID id, String oldPassword, String newPassword);
    void updateStatus(UUID id, UserStatus status);
}
