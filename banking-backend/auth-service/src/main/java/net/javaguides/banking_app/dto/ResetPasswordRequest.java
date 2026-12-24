package net.javaguides.banking_app.dto;
import lombok.Data;

@Data
public class ResetPasswordRequest
{
    private String emailId;
    private String otp;
    private String newPassword;
    private String confirmNewPassword;
}
