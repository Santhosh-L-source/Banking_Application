package net.javaguides.banking_app.service;
import net.javaguides.banking_app.dto.*;
import net.javaguides.banking_app.entity.UserDetails;
import net.javaguides.banking_app.repository.LocalRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Random;

@Service
public class LoginService
{
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private LocalRepository localRepository;
    @Autowired
    private JavaMailSender mailSender;
    @Autowired
    private net.javaguides.banking_app.security.JwtUtil jwtUtil;
    private static final int OTP_VALID_MINUTES = 10;
    public UserResponse getsignup(RegisterRequest request)
    {
        if(!request.getPassword().equals(request.getConfirmPassword()))
        {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Passwords do not match"
            );
        }
        if (localRepository.existsByEmailId(request.getEmailId())){
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Email already exists"
            );
        }
        UserDetails user = new UserDetails();
        user.setName(request.getName());
        user.setEmailId(request.getEmailId());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole("CLIENT");
        UserDetails saved=localRepository.save(user);
        return new UserResponse(saved.getId(),saved.getName(),saved.getEmailId(),saved.getRole(),null);
    }

    public UserResponse verify_login(LoginRequest request)
    {
        UserDetails user = localRepository.findByEmailId(request.getEmailId());
        if (user == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "First SignUp"
            );
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid Email or Password"
            );
        }
        String role = user.getRole() != null ? user.getRole() : "CLIENT";
        String token = jwtUtil.generateToken(user.getEmailId(), user.getId(), role);
        return new UserResponse(user.getId(), user.getName(), user.getEmailId(), role, token);
    }

    public UserResponse getCurrentUser(String emailId)
    {
        UserDetails user = localRepository.findByEmailId(emailId);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }
        String role = user.getRole() != null ? user.getRole() : "CLIENT";
        return new UserResponse(user.getId(), user.getName(), user.getEmailId(), role, null);
    }

    public UserResponse refreshToken(String emailId)
    {
        UserDetails user = localRepository.findByEmailId(emailId);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found");
        }
        String role = user.getRole() != null ? user.getRole() : "CLIENT";
        String token = jwtUtil.generateToken(user.getEmailId(), user.getId(), role);
        return new UserResponse(user.getId(), user.getName(), user.getEmailId(), role, token);
    }

    public UserResponse updateClientInfo(Long userId, UpdateProfileRequest request, String requesterEmail)
    {
        UserDetails requester = localRepository.findByEmailId(requesterEmail);
        if (requester == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized");
        }
        boolean isManager = "MANAGER".equalsIgnoreCase(requester.getRole());
        if (!isManager && !requester.getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not allowed to update another client's info");
        }
        UserDetails target = localRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        if (request.getName() != null && !request.getName().trim().isEmpty()) {
            target.setName(request.getName().trim());
        }
        if (request.getEmailId() != null && !request.getEmailId().trim().isEmpty()) {
            String newEmail = request.getEmailId().trim();
            if (!newEmail.equalsIgnoreCase(target.getEmailId()) && localRepository.existsByEmailId(newEmail)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email already exists");
            }
            target.setEmailId(newEmail);
        }
        if (isManager && request.getRole() != null && !request.getRole().trim().isEmpty()) {
            target.setRole(request.getRole().trim().toUpperCase());
        }
        UserDetails saved = localRepository.save(target);
        String role = saved.getRole() != null ? saved.getRole() : "CLIENT";
        return new UserResponse(saved.getId(), saved.getName(), saved.getEmailId(), role, null);
    }

    public java.util.List<UserResponse> listAllClients(String requesterEmail)
    {
        UserDetails requester = localRepository.findByEmailId(requesterEmail);
        if (requester == null || !"MANAGER".equalsIgnoreCase(requester.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Manager role required");
        }
        java.util.List<UserDetails> all = localRepository.findAll();
        java.util.List<UserResponse> result = new java.util.ArrayList<>();
        for (UserDetails u : all) {
            String role = u.getRole() != null ? u.getRole() : "CLIENT";
            result.add(new UserResponse(u.getId(), u.getName(), u.getEmailId(), role, null));
        }
        return result;
    }

    public String forgotPassword(ForgotPasswordRequest request)
    {
        UserDetails user = localRepository.findByEmailId(request.getEmailId());
        if (user == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No account found with this email"
            );
        }
        String otp = String.valueOf(new Random().nextInt(1000000));
        user.setOtp(otp);
        user.setOtpExpiry(LocalDateTime.now().plusMinutes(OTP_VALID_MINUTES));
        localRepository.save(user);
        SimpleMailMessage mailMessage = new SimpleMailMessage();
        mailMessage.setTo(user.getEmailId());
        mailMessage.setSubject("Password Reset OTP");
        mailMessage.setText("Your OTP for password reset is: " + otp
                + "\nThis code expires in " + OTP_VALID_MINUTES + " minutes.");
        mailSender.send(mailMessage);
        return "OTP sent to your email";
    }

    public String resetPassword(ResetPasswordRequest request)
    {
        UserDetails user = localRepository.findByEmailId(request.getEmailId());
        if (user == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No account found with this email"
            );
        }
        if (user.getOtp() == null || user.getOtpExpiry() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No OTP request found. Please request a new OTP"
            );
        }
        if (LocalDateTime.now().isAfter(user.getOtpExpiry())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "OTP has expired. Please request a new one"
            );
        }
        if(!user.getOtp().equals(request.getOtp())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid OTP"
            );
        }
        if (!request.getNewPassword().equals(request.getConfirmNewPassword())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Passwords do not match"
            );
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setOtp(null);
        user.setOtpExpiry(null);
        localRepository.save(user);
        return "Password reset successful";
    }
}
