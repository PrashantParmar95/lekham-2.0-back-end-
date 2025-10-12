package com.lekham.controller;

import com.lekham.api.RestApiResponse;
import com.lekham.communication.EmailService;
import com.lekham.dto.request.LoginRequest;
import com.lekham.dto.request.OtpRequest;
import com.lekham.dto.response.LoginResponse;
import com.lekham.services.AuthService;
import org.apache.coyote.BadRequestException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {


    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<RestApiResponse<LoginResponse>> login(@RequestBody LoginRequest request) throws IllegalAccessException {

        return authService.loginOtp(request);
    }

    @PostMapping("/login-otp")
    public ResponseEntity<RestApiResponse<LoginResponse>> send(@RequestBody OtpRequest otpRequest) throws IllegalAccessException {
    return authService.verifyOtp(otpRequest);
    }

    @PostMapping("/refresh")
    public ResponseEntity<RestApiResponse<LoginResponse>> refreshToken() throws IllegalAccessException, BadRequestException {
        return authService.refreshToken();
    }

    @PostMapping("/logout")
    public ResponseEntity<RestApiResponse<LoginResponse>> logoutUser() throws IllegalAccessException, BadRequestException {
        return authService.logout();
    }

}
