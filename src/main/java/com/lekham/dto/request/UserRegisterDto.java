package com.lekham.dto.request;

import jakarta.persistence.Column;
import jakarta.validation.constraints.Email;
import lombok.Data;

@Data
public class UserRegisterDto {

    private String user_bio;
    @Email(message = "Invalid email format")
    private String email;
    private String username;
    private String password;
    private String phone_number;
}
