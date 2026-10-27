package vn.edu.huongnghiep.modules.auth;

import java.time.Instant;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import vn.edu.huongnghiep.infrastructure.persistence.*;

@Service
public class GoogleAccountService {
    private final JdbcTemplate jdbc; private final UserRepository users;
    public GoogleAccountService(JdbcTemplate jdbc,UserRepository users){this.jdbc=jdbc;this.users=users;}
    private OAuth2AuthenticationException denied(){return new OAuth2AuthenticationException(new OAuth2Error("access_denied"),"Email chưa được nhà trường duyệt hoặc không khớp tài khoản đã liên kết.");}
    @Transactional
    public void accept(OidcUser google){
        if(!Boolean.TRUE.equals(google.getEmailVerified())||google.getEmail()==null)throw denied();
        String email=google.getEmail().strip().toLowerCase(Locale.ROOT);
        var rows=jdbc.queryForList("select * from approved_google_accounts where email=? and enabled=true for update",email);
        if(rows.size()!=1)throw denied();
        var row=rows.getFirst();UUID bound=(UUID)row.get("user_id");
        var bySubject=users.findByGoogleSubject(google.getSubject());
        UserEntity user;
        if(bound!=null){
            user=users.lockById(bound).orElseThrow(this::denied);
            if(user.googleSubject!=null&&!user.googleSubject.equals(google.getSubject())||bySubject.isPresent()&&!bySubject.get().id.equals(bound))throw denied();
        } else if(bySubject.isPresent()) {
            user=users.lockById(bySubject.get().id).orElseThrow(this::denied);
            // Existing identities must be explicitly linked by admin; never infer ownership from email alone.
            throw denied();
        } else {
            user=new UserEntity();user.id=UUID.randomUUID();user.role="STUDENT";user.active=true;user.createdAt=Instant.now();
            user.displayName=(String)row.get("display_name");
        }
        if(!user.active)throw denied();
        user.googleSubject=google.getSubject();user.email=email;users.saveAndFlush(user);
        jdbc.update("update approved_google_accounts set user_id=? where email=?",user.id,email);
    }
}
