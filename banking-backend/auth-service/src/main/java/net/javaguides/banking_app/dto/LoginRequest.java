package net.javaguides.banking_app.dto;
import lombok.Data;

@Data
public class LoginRequest
{
    private String emailId;
    private String password;
}
