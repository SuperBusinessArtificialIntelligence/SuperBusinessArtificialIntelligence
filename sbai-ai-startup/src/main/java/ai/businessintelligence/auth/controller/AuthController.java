package ai.businessintelligence.auth.controller;

import ai.businessintelligence.auth.entity.User;
import ai.businessintelligence.auth.service.AuthService;
import ai.businessintelligence.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    @Autowired private AuthService authService;

    @PostMapping("/login")
    public ApiResponse<?> login(@RequestBody Map<String,String> req) {
        return ApiResponse.ok(authService.login(req.get("username"), req.get("password")));
    }

    @PostMapping("/register")
    public ApiResponse<?> register(@RequestBody User user) {
        return ApiResponse.ok(authService.register(user));
    }

    @PostMapping("/refresh")
    public ApiResponse<?> refresh(@RequestHeader("Authorization") String auth) {
        return ApiResponse.ok(authService.refreshToken(auth.replace("Bearer ", "")));
    }

    @PostMapping("/logout")
    public ApiResponse<?> logout(@RequestHeader("Authorization") String auth) {
        authService.logout(auth.replace("Bearer ", ""));
        return ApiResponse.ok();
    }
}
