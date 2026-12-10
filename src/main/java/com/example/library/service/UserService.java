package com.example.library.service;

import com.example.library.dto.request.RegisterRequest;
import com.example.library.dto.response.UserResponse;
import com.example.library.enums.Role;
import com.example.library.model.UserModel;
import com.example.library.repository.UserRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.Set;

@Service
@Validated
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private Validator validator;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public UserModel findUserByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    public void setPasswordResetMetadata(String email) {
        UserModel user = findUserByEmail(email);
        if (user != null) {
            user.setPasswordResetSentAt(LocalDateTime.now());
            user.setPasswordResetExpiry(LocalDateTime.now().plusHours(1));
            userRepository.save(user);
        }
    }

    public UserModel findUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public java.util.Optional<UserModel> getUserById(Long id) {
        return userRepository.findById(id);
    }

    /**
     * 建立一般使用者 (RegisterRequest -> Entity)
     * 預設角色: ROLE_USER
     */
    public Long addUser(RegisterRequest request) {
        return createUser(request, Role.ROLE_USER);
    }

    /**
     * 建立管理員 (RegisterRequest -> Entity)
     * 預設角色: ROLE_ADMIN
     */
    public Long addAdmin(RegisterRequest request) {
        return createUser(request, Role.ROLE_ADMIN);
    }

    // 核心建立邏輯: 合併 addUser 與 addAdmin
    private Long createUser(RegisterRequest request, Role role) {
        UserModel user = new UserModel();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());

        // 設定角色
        user.setRole(role.name());

        // 加密密碼
        user.setPassword(passwordEncoder.encode(request.getPassword()));

        UserModel savedUser = userRepository.save(user);
        return savedUser.getId();
    }

    // 取得分頁的使用者列表
    public org.springframework.data.domain.Page<UserResponse> getAllUsers(int page, int size) {
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(page, size);
        return userRepository.findAll(pageable)
                .map(u -> new UserResponse(u.getId(), u.getUsername(), u.getEmail(), u.getRole()));
    }

    // 檢查是否登入
    public boolean isLogin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return !(authentication == null || authentication instanceof AnonymousAuthenticationToken);
    }

    public String getUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return auth.getName();
    }

    public boolean isAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || auth instanceof AnonymousAuthenticationToken) {
            return false;
        }

        for (GrantedAuthority authority : auth.getAuthorities()) {
            if (Role.ROLE_ADMIN.name().equals(authority.getAuthority())) {
                return true;
            }
        }
        return false;
    }

    public void updatePassword(UserModel user, String newPassword) {
        // 1. Validate the new password using RegisterRequest rules
        RegisterRequest tempDto = new RegisterRequest();
        tempDto.setPassword(newPassword);

        Set<ConstraintViolation<RegisterRequest>> violations = validator.validateProperty(tempDto, "password");

        if (!violations.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (ConstraintViolation<RegisterRequest> constraintViolation : violations) {
                sb.append(constraintViolation.getMessage()).append(" ");
            }
            throw new ConstraintViolationException(sb.toString(), violations);
        }

        // 2. Encode and save
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setPasswordResetExpiry(null);
        user.setPasswordResetSentAt(null);
        userRepository.save(user);
    }

    public void updateEmail(UserModel user, String newEmail) {
        // 1. Validate the new email using RegisterRequest rules
        RegisterRequest tempDto = new RegisterRequest();
        tempDto.setEmail(newEmail);

        Set<ConstraintViolation<RegisterRequest>> violations = validator.validateProperty(tempDto, "email");

        if (!violations.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (ConstraintViolation<RegisterRequest> constraintViolation : violations) {
                sb.append(constraintViolation.getMessage()).append(" ");
            }
            throw new ConstraintViolationException(sb.toString(), violations);
        }

        // 2. Update and save
        user.setEmail(newEmail);
        userRepository.save(user);
    }

    public void switchUserRole(Long userId) {
        userRepository.findById(userId).ifPresent(user -> {
            if (Role.ROLE_USER.name().equals(user.getRole())) {
                user.setRole(Role.ROLE_ADMIN.name());
            } else {
                user.setRole(Role.ROLE_USER.name());
            }
            userRepository.save(user);
        });
    }

    public boolean verifyPassword(String username, String rawPassword) {
        UserModel user = userRepository.findByUsername(username);
        if (user == null) {
            return false;
        }
        return passwordEncoder.matches(rawPassword, user.getPassword());
    }
}
