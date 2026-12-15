package vn.edu.huongnghiep.infrastructure.persistence;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface UserRepository extends JpaRepository<UserEntity, UUID> {
    Optional<UserEntity> findByGoogleSubject(String subject);
    @Query(value="select u.* from app_users u join approved_google_accounts a on a.user_id=u.id where u.google_subject=:subject and a.enabled=true",nativeQuery=true)
    Optional<UserEntity> findApprovedGoogleUser(@Param("subject") String subject);
    Optional<UserEntity> findByLocalUsername(String username);
    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from UserEntity u where u.id=:id")
    Optional<UserEntity> lockById(@Param("id") UUID id);
}
