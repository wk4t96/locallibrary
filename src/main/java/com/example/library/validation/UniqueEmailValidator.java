package com.example.library.validation;

import com.example.library.service.UserService;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class UniqueEmailValidator implements ConstraintValidator<UniqueEmail, String> {

    private UserService userService;

    // 無參構造給 Hibernate Validator
    public UniqueEmailValidator() {
    }

    // Spring 注入建構子
    @Autowired
    public void setUserService(UserService userService) {
        this.userService = userService;
    }

    @Override
    public boolean isValid(String email, ConstraintValidatorContext context) {
        if (email == null) return true; // 依需求決定 null 是否允許
        if (userService == null) return true; // 避免 validator 還沒注入時 NullPointer
        return userService.findUserByEmail(email) == null;
    }
}
