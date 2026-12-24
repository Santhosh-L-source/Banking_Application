package net.javaguides.banking_app.repository;
import net.javaguides.banking_app.entity.UserDetails;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LocalRepository  extends JpaRepository<UserDetails, Long>
{

    boolean existsByEmailId(String emailId);
    net.javaguides.banking_app.entity.UserDetails findByEmailId(String emailId);
}
