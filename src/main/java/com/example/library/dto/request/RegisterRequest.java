package com.example.library.dto.request;

import com.example.library.validation.UniqueEmail;
import com.example.library.validation.UniqueUsername;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegisterRequest {

    @NotBlank(message = "帳號不可為空")
    @UniqueUsername
    private String username;

    @Email(message = "信箱格式錯誤")
    @NotBlank(message = "信箱不可為空")
    @UniqueEmail
    private String email;

    @Size(min = 8, message = "密碼不可少於8位")
    @NotBlank(message = "密碼不可為空")
    @Pattern(regexp = "^(?=.*[0-9])(?=.*[a-zA-Z]).*$", message = "密碼必須包含英文字母和數字")
    private String password;
}
