
package net.javaguides.banking_app.entity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.javaguides.banking_app.dto.UserResponse;

@Entity
@Table(name="user_table")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserDetails extends UserResponse {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    @Column(name="email_id",unique = true)
    private String emailId;
    private String password;
    private String otp;
    private java.time.LocalDateTime otpExpiry;

    @Column(length = 512)
    private String refreshToken;

    @Column(nullable = false)
    private String role = "CLIENT";
}