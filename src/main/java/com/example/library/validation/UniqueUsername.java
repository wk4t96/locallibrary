package com.example.library.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// 定義註解，在 user package 底下建立一個 java annoation，名稱為 UniqueUsername
@Constraint(validatedBy = UniqueUsernameValidator.class)
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface UniqueUsername {
    String message() default "此帳號已被使用，請換一組";
    Class<?>[] groups() default { };
    Class<? extends Payload>[] payload() default { };
}