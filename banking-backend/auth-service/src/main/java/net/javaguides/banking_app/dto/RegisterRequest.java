package net.javaguides.banking_app.dto;
import lombok.Data;

@Data
public class RegisterRequest
{
    private String name;
    private String emailId;
    private String password;
    private String confirmPassword;
    private String role;
}
