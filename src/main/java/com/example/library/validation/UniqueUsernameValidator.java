package com.example.library.validation;

import com.example.library.service.UserService;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class UniqueUsernameValidator implements ConstraintValidator<UniqueUsername, String> {

    private UserService userService;

    // 無參構造給 Hibernate Validator
    public UniqueUsernameValidator() {
    }

    // Spring 注入 UserService
    @Autowired
    public void setUserService(UserService userService) {
        this.userService = userService;
    }

    @Override
    public boolean isValid(String username, ConstraintValidatorContext context) {
        if (username == null) return true;            // 可依需求允許 null
        if (userService == null) return true;         // 避免 validator 還沒注入時 NullPointer
        return userService.findUserByUsername(username) == null;
    }
}
