package net.javaguides.banking_app.controller;
import net.javaguides.banking_app.dto.*;
import net.javaguides.banking_app.entity.UserDetails;
import net.javaguides.banking_app.service.LoginService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
@CrossOrigin(originPatterns = "*", allowCredentials = "true")
public class LoginController
{
    @Autowired
    public LoginService login_details;
    @PostMapping("/signup")
    public UserResponse signup(@RequestBody RegisterRequest user_details)
    {
        return login_details.getsignup(user_details);
    }
    @PostMapping("/login")
    public UserResponse login(@RequestBody LoginRequest loginRequest)
    {
        return login_details.verify_login(loginRequest);
    }
    @PostMapping("/forgot-password")
    public String forgotPassword(@RequestBody ForgotPasswordRequest request)
    {
        return login_details.forgotPassword(request);
    }
    @PostMapping("/reset-password")
    public String resetPassword(@RequestBody ResetPasswordRequest request)
    {
        return login_details.resetPassword(request);
    }

    @GetMapping("/me")
    public UserResponse me(org.springframework.security.core.Authentication authentication)
    {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated");
        }
        return login_details.getCurrentUser(authentication.getName());
    }

    @PostMapping("/refresh")
    public UserResponse refresh(org.springframework.security.core.Authentication authentication)
    {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated");
        }
        return login_details.refreshToken(authentication.getName());
    }

    @PutMapping("/users/{userId}")
    public UserResponse updateClientInfo(@PathVariable Long userId,
                                         @RequestBody UpdateProfileRequest request,
                                         org.springframework.security.core.Authentication authentication)
    {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated");
        }
        return login_details.updateClientInfo(userId, request, authentication.getName());
    }

    @GetMapping("/users")
    public java.util.List<UserResponse> listClients(org.springframework.security.core.Authentication authentication)
    {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated");
        }
        return login_details.listAllClients(authentication.getName());
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<String> handleResponseStatusException(ResponseStatusException ex)
    {
        HttpStatus status = HttpStatus.valueOf(ex.getStatusCode().value());
        return ResponseEntity.status(status).body(ex.getReason());
    }
}
