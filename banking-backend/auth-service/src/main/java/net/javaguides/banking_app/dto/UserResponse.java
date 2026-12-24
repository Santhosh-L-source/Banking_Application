package net.javaguides.banking_app.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Data
@AllArgsConstructor
public class UserResponse
{
    private Long id;
    private String name;
    private String emailId;
    private String role;
    private String token;

    public UserResponse(Long id, String name, String emailId) {
        this.id = id;
        this.name = name;
        this.emailId = emailId;
    }

    public UserResponse(Long id, String name, String emailId, String token) {
        this.id = id;
        this.name = name;
        this.emailId = emailId;
        this.token = token;
    }
}
