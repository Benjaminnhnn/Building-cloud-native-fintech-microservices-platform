import os

base_dir = "/home/hoang_viet/k8s-fintech-platform/services/user-service"

files = {
    # 1. Main Application
    "src/main/java/com/fintech/user/UserServiceApplication.java": """package com.fintech.user;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Main application class for User Service.
 */
@SpringBootApplication
@EnableJpaAuditing
public class UserServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(UserServiceApplication.class, args);
    }
}
""",

    # 2. Domain Layer -> Models
    "src/main/java/com/fintech/user/domain/model/User.java": """package com.fintech.user.domain.model;

import com.fintech.common.domain.model.AuditableEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * User Entity.
 */
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String firstName;

    @Column(nullable = false)
    private String lastName;

    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserStatus status = UserStatus.ACTIVE;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "user_roles",
        joinColumns = @JoinColumn(name = "user_id"),
        inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    @Builder.Default
    private Set<Role> roles = new HashSet<>();
}
""",
    "src/main/java/com/fintech/user/domain/model/Role.java": """package com.fintech.user.domain.model;

import jakarta.persistence.*;
import lombok.*;

import java.util.HashSet;
import java.util.Set;

/**
 * Role Entity.
 */
@Entity
@Table(name = "roles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Role {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true)
    private RoleName name;

    private String description;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "role_permissions",
        joinColumns = @JoinColumn(name = "role_id"),
        inverseJoinColumns = @JoinColumn(name = "permission_id")
    )
    @Builder.Default
    private Set<Permission> permissions = new HashSet<>();
}
""",
    "src/main/java/com/fintech/user/domain/model/Permission.java": """package com.fintech.user.domain.model;

import jakarta.persistence.*;
import lombok.*;

/**
 * Permission Entity.
 */
@Entity
@Table(name = "permissions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Permission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    private String description;
}
""",
    "src/main/java/com/fintech/user/domain/model/UserStatus.java": """package com.fintech.user.domain.model;

/**
 * User status enumeration.
 */
public enum UserStatus {
    ACTIVE,
    INACTIVE,
    SUSPENDED,
    DELETED
}
""",
    "src/main/java/com/fintech/user/domain/model/RoleName.java": """package com.fintech.user.domain.model;

/**
 * Role name enumeration.
 */
public enum RoleName {
    ROLE_USER,
    ROLE_ADMIN,
    ROLE_MANAGER
}
""",
    
    "src/main/java/com/fintech/common/domain/model/AuditableEntity.java": """package com.fintech.common.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Getter
@Setter
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class AuditableEntity {

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @CreatedBy
    @Column(name = "created_by", updatable = false)
    private String createdBy;

    @LastModifiedBy
    @Column(name = "updated_by")
    private String updatedBy;
}
""",
    
    # 2. Domain Layer -> Ports
    "src/main/java/com/fintech/user/domain/port/inbound/UserServicePort.java": """package com.fintech.user.domain.port.inbound;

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
""",
    "src/main/java/com/fintech/user/domain/port/inbound/AuthServicePort.java": """package com.fintech.user.domain.port.inbound;

import com.fintech.user.adapter.inbound.rest.dto.AuthResponse;

public interface AuthServicePort {
    AuthResponse authenticate(String email, String password);
    AuthResponse refreshToken(String refreshToken);
    boolean validateToken(String token);
    void logout(String token);
}
""",
    "src/main/java/com/fintech/user/domain/port/outbound/UserRepositoryPort.java": """package com.fintech.user.domain.port.outbound;

import com.fintech.user.domain.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.UUID;

public interface UserRepositoryPort {
    User save(User user);
    Optional<User> findById(UUID id);
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    Page<User> findAll(Pageable pageable);
    void deleteById(UUID id);
}
""",
    "src/main/java/com/fintech/user/domain/port/outbound/RoleRepositoryPort.java": """package com.fintech.user.domain.port.outbound;

import com.fintech.user.domain.model.Role;
import com.fintech.user.domain.model.RoleName;

import java.util.List;
import java.util.Optional;

public interface RoleRepositoryPort {
    Optional<Role> findByName(RoleName name);
    List<Role> findAll();
}
""",

    # 2. Domain Layer -> Service Impl
    "src/main/java/com/fintech/user/domain/service/UserServiceImpl.java": """package com.fintech.user.domain.service;

import com.fintech.user.domain.model.Role;
import com.fintech.user.domain.model.RoleName;
import com.fintech.user.domain.model.User;
import com.fintech.user.domain.model.UserStatus;
import com.fintech.user.domain.port.inbound.UserServicePort;
import com.fintech.user.domain.port.outbound.RoleRepositoryPort;
import com.fintech.user.domain.port.outbound.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
    private final ApplicationEventPublisher eventPublisher;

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
}
""",
    "src/main/java/com/fintech/user/domain/service/AuthServiceImpl.java": """package com.fintech.user.domain.service;

import com.fintech.user.adapter.inbound.rest.dto.AuthResponse;
import com.fintech.user.domain.model.User;
import com.fintech.user.domain.port.inbound.AuthServicePort;
import com.fintech.user.domain.port.outbound.UserRepositoryPort;
import com.fintech.user.config.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthServicePort {

    private final UserRepositoryPort userRepositoryPort;
    private final JwtTokenProvider jwtTokenProvider;
    private final PasswordEncoder passwordEncoder;
    private final RedisTemplate<String, String> redisTemplate;

    @Override
    public AuthResponse authenticate(String email, String password) {
        User user = userRepositoryPort.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));
                
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new IllegalArgumentException("Invalid email or password");
        }
        
        String accessToken = jwtTokenProvider.generateToken(user.getEmail());
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.getEmail());
        
        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtTokenProvider.getExpiration())
                .build();
    }

    @Override
    public AuthResponse refreshToken(String refreshToken) {
        if (!jwtTokenProvider.validateToken(refreshToken)) {
            throw new IllegalArgumentException("Invalid refresh token");
        }
        
        String email = jwtTokenProvider.getEmailFromToken(refreshToken);
        String newAccessToken = jwtTokenProvider.generateToken(email);
        
        return AuthResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtTokenProvider.getExpiration())
                .build();
    }

    @Override
    public boolean validateToken(String token) {
        if (redisTemplate.hasKey("blacklist:" + token)) {
            return false;
        }
        return jwtTokenProvider.validateToken(token);
    }

    @Override
    public void logout(String token) {
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        if (jwtTokenProvider.validateToken(token)) {
            long expiration = jwtTokenProvider.getRemainingExpiration(token);
            redisTemplate.opsForValue().set("blacklist:" + token, "logout", Duration.ofMillis(expiration));
        }
    }
}
""",

    # 3. Adapter Layer -> Rest Controllers
    "src/main/java/com/fintech/user/adapter/inbound/rest/AuthController.java": """package com.fintech.user.adapter.inbound.rest;

import com.fintech.user.adapter.inbound.rest.dto.AuthResponse;
import com.fintech.user.adapter.inbound.rest.dto.CreateUserRequest;
import com.fintech.user.adapter.inbound.rest.dto.LoginRequest;
import com.fintech.user.adapter.inbound.rest.mapper.UserMapper;
import com.fintech.user.domain.model.User;
import com.fintech.user.domain.port.inbound.AuthServicePort;
import com.fintech.user.domain.port.inbound.UserServicePort;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthServicePort authServicePort;
    private final UserServicePort userServicePort;
    private final UserMapper userMapper;

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody CreateUserRequest request) {
        User user = userMapper.toEntity(request);
        userServicePort.createUser(user);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authServicePort.authenticate(request.getEmail(), request.getPassword());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@RequestParam String refreshToken) {
        AuthResponse response = authServicePort.refreshToken(refreshToken);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader("Authorization") String token) {
        authServicePort.logout(token);
        return ResponseEntity.noContent().build();
    }
}
""",
    "src/main/java/com/fintech/user/adapter/inbound/rest/UserController.java": """package com.fintech.user.adapter.inbound.rest;

import com.fintech.user.adapter.inbound.rest.dto.ChangePasswordRequest;
import com.fintech.user.adapter.inbound.rest.dto.UpdateUserRequest;
import com.fintech.user.adapter.inbound.rest.dto.UserResponse;
import com.fintech.user.adapter.inbound.rest.mapper.UserMapper;
import com.fintech.user.domain.model.User;
import com.fintech.user.domain.model.UserStatus;
import com.fintech.user.domain.port.inbound.UserServicePort;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserServicePort userServicePort;
    private final UserMapper userMapper;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<UserResponse>> listUsers(Pageable pageable) {
        Page<User> users = userServicePort.listUsers(pageable);
        return ResponseEntity.ok(users.map(userMapper::toResponse));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getUserById(@PathVariable UUID id) {
        User user = userServicePort.getUserById(id);
        return ResponseEntity.ok(userMapper.toResponse(user));
    }

    @PutMapping("/{id}")
    public ResponseEntity<UserResponse> updateUser(@PathVariable UUID id, @Valid @RequestBody UpdateUserRequest request) {
        User user = new User();
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setPhone(request.getPhone());
        User updated = userServicePort.updateUser(id, user);
        return ResponseEntity.ok(userMapper.toResponse(updated));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteUser(@PathVariable UUID id) {
        userServicePort.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> updateStatus(@PathVariable UUID id, @RequestParam UserStatus status) {
        userServicePort.updateStatus(id, status);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/password")
    public ResponseEntity<Void> changePassword(@PathVariable UUID id, @Valid @RequestBody ChangePasswordRequest request) {
        userServicePort.changePassword(id, request.getOldPassword(), request.getNewPassword());
        return ResponseEntity.noContent().build();
    }
}
""",

    # 3. Adapter Layer -> DTOs
    "src/main/java/com/fintech/user/adapter/inbound/rest/dto/CreateUserRequest.java": """package com.fintech.user.adapter.inbound.rest.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateUserRequest {
    @NotBlank
    @Email
    private String email;

    @NotBlank
    @Size(min = 8)
    private String password;

    @NotBlank
    private String firstName;

    @NotBlank
    private String lastName;

    private String phone;
}
""",
    "src/main/java/com/fintech/user/adapter/inbound/rest/dto/UpdateUserRequest.java": """package com.fintech.user.adapter.inbound.rest.dto;

import lombok.Data;

@Data
public class UpdateUserRequest {
    private String firstName;
    private String lastName;
    private String phone;
}
""",
    "src/main/java/com/fintech/user/adapter/inbound/rest/dto/LoginRequest.java": """package com.fintech.user.adapter.inbound.rest.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {
    @NotBlank
    private String email;

    @NotBlank
    private String password;
}
""",
    "src/main/java/com/fintech/user/adapter/inbound/rest/dto/AuthResponse.java": """package com.fintech.user.adapter.inbound.rest.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AuthResponse {
    private String accessToken;
    private String refreshToken;
    private String tokenType;
    private long expiresIn;
}
""",
    "src/main/java/com/fintech/user/adapter/inbound/rest/dto/UserResponse.java": """package com.fintech.user.adapter.inbound.rest.dto;

import com.fintech.user.domain.model.UserStatus;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

@Data
public class UserResponse {
    private UUID id;
    private String email;
    private String firstName;
    private String lastName;
    private String phone;
    private UserStatus status;
    private Set<String> roles;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
""",
    "src/main/java/com/fintech/user/adapter/inbound/rest/dto/ChangePasswordRequest.java": """package com.fintech.user.adapter.inbound.rest.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ChangePasswordRequest {
    private String oldPassword;

    @Size(min = 8)
    private String newPassword;
}
""",

    # 3. Adapter Layer -> Mapper
    "src/main/java/com/fintech/user/adapter/inbound/rest/mapper/UserMapper.java": """package com.fintech.user.adapter.inbound.rest.mapper;

import com.fintech.user.adapter.inbound.rest.dto.CreateUserRequest;
import com.fintech.user.adapter.inbound.rest.dto.UserResponse;
import com.fintech.user.domain.model.Role;
import com.fintech.user.domain.model.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "roles", source = "roles", qualifiedByName = "mapRoles")
    UserResponse toResponse(User user);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "roles", ignore = true)
    User toEntity(CreateUserRequest request);

    List<UserResponse> toResponseList(List<User> users);

    @Named("mapRoles")
    default Set<String> mapRoles(Set<Role> roles) {
        if (roles == null) return null;
        return roles.stream()
                .map(role -> role.getName().name())
                .collect(Collectors.toSet());
    }
}
""",

    # 3. Adapter Layer -> Persistence
    "src/main/java/com/fintech/user/adapter/outbound/persistence/UserJpaRepository.java": """package com.fintech.user.adapter.outbound.persistence;

import com.fintech.user.domain.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface UserJpaRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
}
""",
    "src/main/java/com/fintech/user/adapter/outbound/persistence/RoleJpaRepository.java": """package com.fintech.user.adapter.outbound.persistence;

import com.fintech.user.domain.model.Role;
import com.fintech.user.domain.model.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface RoleJpaRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByName(RoleName name);
}
""",
    "src/main/java/com/fintech/user/adapter/outbound/persistence/UserRepositoryAdapter.java": """package com.fintech.user.adapter.outbound.persistence;

import com.fintech.user.domain.model.User;
import com.fintech.user.domain.port.outbound.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class UserRepositoryAdapter implements UserRepositoryPort {

    private final UserJpaRepository jpaRepository;

    @Override
    public User save(User user) {
        return jpaRepository.save(user);
    }

    @Override
    public Optional<User> findById(UUID id) {
        return jpaRepository.findById(id);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return jpaRepository.findByEmail(email);
    }

    @Override
    public boolean existsByEmail(String email) {
        return jpaRepository.existsByEmail(email);
    }

    @Override
    public Page<User> findAll(Pageable pageable) {
        return jpaRepository.findAll(pageable);
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }
}
""",
    "src/main/java/com/fintech/user/adapter/outbound/persistence/RoleRepositoryAdapter.java": """package com.fintech.user.adapter.outbound.persistence;

import com.fintech.user.domain.model.Role;
import com.fintech.user.domain.model.RoleName;
import com.fintech.user.domain.port.outbound.RoleRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class RoleRepositoryAdapter implements RoleRepositoryPort {

    private final RoleJpaRepository jpaRepository;

    @Override
    public Optional<Role> findByName(RoleName name) {
        return jpaRepository.findByName(name);
    }

    @Override
    public List<Role> findAll() {
        return jpaRepository.findAll();
    }
}
""",

    # 3. Adapter Layer -> Kafka Events (basic stub)
    "src/main/java/com/fintech/common/domain/event/DomainEvent.java": """package com.fintech.common.domain.event;

import java.time.LocalDateTime;
import java.util.UUID;

public abstract class DomainEvent {
    private final UUID eventId = UUID.randomUUID();
    private final LocalDateTime occurredOn = LocalDateTime.now();
    
    public UUID getEventId() { return eventId; }
    public LocalDateTime getOccurredOn() { return occurredOn; }
}
""",
    "src/main/java/com/fintech/user/adapter/outbound/kafka/UserCreatedEvent.java": """package com.fintech.user.adapter.outbound.kafka;

import com.fintech.common.domain.event.DomainEvent;
import com.fintech.user.domain.model.User;
import lombok.Getter;

import java.util.UUID;

@Getter
public class UserCreatedEvent extends DomainEvent {
    private final UUID userId;
    private final String email;
    private final String firstName;
    private final String lastName;

    public UserCreatedEvent(User user) {
        this.userId = user.getId();
        this.email = user.getEmail();
        this.firstName = user.getFirstName();
        this.lastName = user.getLastName();
    }
}
""",
    "src/main/java/com/fintech/user/adapter/outbound/kafka/UserUpdatedEvent.java": """package com.fintech.user.adapter.outbound.kafka;

import com.fintech.common.domain.event.DomainEvent;
import com.fintech.user.domain.model.User;
import lombok.Getter;

import java.util.UUID;

@Getter
public class UserUpdatedEvent extends DomainEvent {
    private final UUID userId;

    public UserUpdatedEvent(User user) {
        this.userId = user.getId();
    }
}
""",

    # 4. Config
    "src/main/java/com/fintech/user/config/SecurityConfig.java": """package com.fintech.user.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .cors(cors -> cors.configurationSource(request -> {
                CorsConfiguration config = new CorsConfiguration();
                config.setAllowedOrigins(List.of("*"));
                config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH"));
                config.setAllowedHeaders(List.of("*"));
                return config;
            }))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/v1/auth/**", "/actuator/**", "/v3/api-docs/**").permitAll()
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
            
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
""",
    "src/main/java/com/fintech/user/config/JwtTokenProvider.java": """package com.fintech.user.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Date;

@Component
public class JwtTokenProvider {

    @Value("${jwt.secret:defaultSecretKeyWithAtLeast32CharactersForHmacSha256}")
    private String jwtSecret;

    @Value("${jwt.expiration:3600000}")
    private long jwtExpiration;

    @Value("${jwt.refresh-expiration:86400000}")
    private long refreshExpiration;

    private Key getSigningKey() {
        return Keys.hmacShaKeyFor(jwtSecret.getBytes());
    }

    public String generateToken(String email) {
        return Jwts.builder()
                .setSubject(email)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + jwtExpiration))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    public String generateRefreshToken(String email) {
        return Jwts.builder()
                .setSubject(email)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + refreshExpiration))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    public boolean validateToken(String token) {
        try {
            Jwts.parserBuilder().setSigningKey(getSigningKey()).build().parseClaimsJws(token);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    public String getEmailFromToken(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
        return claims.getSubject();
    }

    public long getExpiration() {
        return jwtExpiration;
    }

    public long getRemainingExpiration(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
        return claims.getExpiration().getTime() - System.currentTimeMillis();
    }
}
""",
    "src/main/java/com/fintech/user/config/JwtAuthenticationFilter.java": """package com.fintech.user.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider tokenProvider;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        try {
            String jwt = getJwtFromRequest(request);

            if (StringUtils.hasText(jwt) && tokenProvider.validateToken(jwt)) {
                String email = tokenProvider.getEmailFromToken(jwt);

                UserDetails userDetails = User.withUsername(email).password("").authorities(new ArrayList<>()).build();
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
                
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        } catch (Exception ex) {
            logger.error("Could not set user authentication in security context", ex);
        }

        filterChain.doFilter(request, response);
    }

    private String getJwtFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
""",

    # 5. Application configs
    "src/main/resources/application.yml": """server:
  port: 8081

spring:
  application:
    name: user-service
  datasource:
    url: ${DB_URL:jdbc:postgresql://localhost:5432/userdb}
    username: ${DB_USERNAME:postgres}
    password: ${DB_PASSWORD:postgres}
  jpa:
    hibernate:
      ddl-auto: validate
    show-sql: false
    database-platform: org.hibernate.dialect.PostgreSQLDialect
  flyway:
    enabled: true
  kafka:
    bootstrap-servers: ${KAFKA_BOOTSTRAP_SERVERS:localhost:9092}
  data:
    redis:
      host: ${REDIS_HOST:localhost}
      port: ${REDIS_PORT:6379}
      password: ${REDIS_PASSWORD:}

jwt:
  secret: ${JWT_SECRET:veryLongSecretKeyForJwtSigning1234567890}
  expiration: 3600000
  refresh-expiration: 86400000

management:
  endpoints:
    web:
      exposure:
        include: health, info, prometheus
  metrics:
    tags:
      application: user-service

springdoc:
  api-docs:
    path: /v3/api-docs

logging:
  level:
    root: INFO
""",
    "src/main/resources/application-dev.yml": """spring:
  jpa:
    show-sql: true
    properties:
      hibernate:
        format_sql: true

logging:
  level:
    root: INFO
    com.fintech: DEBUG
""",
    "src/main/resources/logback-spring.xml": """<?xml version="1.0" encoding="UTF-8"?>
<configuration>
    <include resource="org/springframework/boot/logging/logback/defaults.xml"/>
    <include resource="org/springframework/boot/logging/logback/console-appender.xml" />

    <appender name="CONSOLE" class="ch.qos.logback.core.ConsoleAppender">
        <encoder>
            <pattern>%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n</pattern>
        </encoder>
    </appender>

    <root level="INFO">
        <appender-ref ref="CONSOLE" />
    </root>
</configuration>
""",

    # 6. Flyway Migrations
    "src/main/resources/db/migration/V1__create_users_table.sql": """CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    phone VARCHAR(20),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    created_by VARCHAR(255),
    updated_by VARCHAR(255)
);

CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_status ON users(status);
""",
    "src/main/resources/db/migration/V2__create_roles_permissions_tables.sql": """CREATE TABLE roles (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(255)
);

CREATE TABLE permissions (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(255)
);

CREATE TABLE user_roles (
    user_id UUID REFERENCES users(id) ON DELETE CASCADE,
    role_id BIGINT REFERENCES roles(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE role_permissions (
    role_id BIGINT REFERENCES roles(id) ON DELETE CASCADE,
    permission_id BIGINT REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);
""",
    "src/main/resources/db/migration/V3__seed_roles_permissions.sql": """-- Insert Roles
INSERT INTO roles (name, description) VALUES ('ROLE_USER', 'Standard User');
INSERT INTO roles (name, description) VALUES ('ROLE_ADMIN', 'Administrator');
INSERT INTO roles (name, description) VALUES ('ROLE_MANAGER', 'Manager');

-- Insert Permissions
INSERT INTO permissions (name, description) VALUES ('USER_READ', 'Read users');
INSERT INTO permissions (name, description) VALUES ('USER_WRITE', 'Write users');
INSERT INTO permissions (name, description) VALUES ('USER_DELETE', 'Delete users');
INSERT INTO permissions (name, description) VALUES ('ACCOUNT_READ', 'Read accounts');
INSERT INTO permissions (name, description) VALUES ('ACCOUNT_WRITE', 'Write accounts');
INSERT INTO permissions (name, description) VALUES ('TRANSACTION_READ', 'Read transactions');
INSERT INTO permissions (name, description) VALUES ('TRANSACTION_WRITE', 'Write transactions');
INSERT INTO permissions (name, description) VALUES ('ADMIN_ACCESS', 'Admin access');

-- Assign permissions to roles
-- Admin gets all
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p WHERE r.name = 'ROLE_ADMIN';

-- User gets basic read
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p WHERE r.name = 'ROLE_USER' AND p.name IN ('USER_READ', 'ACCOUNT_READ', 'TRANSACTION_READ');
""",

    # 7. Dockerfile
    "Dockerfile": """FROM eclipse-temurin:21-jdk as builder
WORKDIR /app
COPY . .
RUN ./mvnw clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=builder /app/target/*.jar app.jar

RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

EXPOSE 8081
HEALTHCHECK --interval=30s --timeout=3s \
  CMD wget -q -O - http://localhost:8081/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]
"""
}

for filepath, content in files.items():
    full_path = os.path.join(base_dir, filepath)
    os.makedirs(os.path.dirname(full_path), exist_ok=True)
    with open(full_path, "w") as f:
        f.write(content)
print("Files generated successfully.")
