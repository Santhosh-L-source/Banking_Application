package net.javaguides.banking_app.dto;

import lombok.Data;

@Data
public class UpdateProfileRequest {
    private String name;
    private String emailId;
    private String role;
}
