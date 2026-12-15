package vn.edu.huongnghiep;

import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import vn.edu.huongnghiep.infrastructure.persistence.*;
import vn.edu.huongnghiep.modules.auth.GoogleAccountService;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;

class GoogleAccountServiceTest {
    JdbcTemplate jdbc=mock(JdbcTemplate.class);UserRepository users=mock(UserRepository.class);
    GoogleAccountService service=new GoogleAccountService(jdbc,users);
    OidcUser google(){var g=mock(OidcUser.class);when(g.getEmail()).thenReturn("Student@Example.com");when(g.getEmailVerified()).thenReturn(true);when(g.getSubject()).thenReturn("verified-google-subject");return g;}
    void allow(UUID id){Map<String,Object> row=new HashMap<>();row.put("user_id",id);row.put("display_name","Học sinh đã duyệt");when(jdbc.queryForList(anyString(),eq("student@example.com"))).thenReturn(List.of(row));}
    @Test void unverifiedEmailCannotUseAllowlist(){var g=google();when(g.getEmailVerified()).thenReturn(false);assertThatThrownBy(()->service.accept(g)).isInstanceOf(OAuth2AuthenticationException.class);verifyNoInteractions(jdbc,users);}
    @Test void unapprovedEmailCannotCreateAccount(){assertThatThrownBy(()->service.accept(google())).isInstanceOf(OAuth2AuthenticationException.class);verifyNoInteractions(users);}
    @Test void explicitLinkPreservesExistingIdentityAndHistory(){UUID id=UUID.randomUUID();allow(id);var u=new UserEntity();u.id=id;u.active=true;u.role="STUDENT";u.localUsername="student";u.displayName="Tên đã lưu";when(users.lockById(id)).thenReturn(Optional.of(u));service.accept(google());assertThat(u.id).isEqualTo(id);assertThat(u.localUsername).isEqualTo("student");assertThat(u.displayName).isEqualTo("Tên đã lưu");assertThat(u.googleSubject).isEqualTo("verified-google-subject");verify(users).saveAndFlush(u);}
    @Test void mismatchedSubjectCannotTakeOverLinkedAccount(){UUID id=UUID.randomUUID();allow(id);var u=new UserEntity();u.id=id;u.active=true;u.googleSubject="another-subject";when(users.lockById(id)).thenReturn(Optional.of(u));assertThatThrownBy(()->service.accept(google())).isInstanceOf(OAuth2AuthenticationException.class);verify(users,never()).saveAndFlush(any());}
    @Test void disabledAccountCannotLoginWithGoogle(){UUID id=UUID.randomUUID();allow(id);var u=new UserEntity();u.id=id;u.active=false;when(users.lockById(id)).thenReturn(Optional.of(u));assertThatThrownBy(()->service.accept(google())).isInstanceOf(OAuth2AuthenticationException.class);}
    @Test void newApprovedEmailCreatesOnlyStudent(){allow(null);service.accept(google());var captor=org.mockito.ArgumentCaptor.forClass(UserEntity.class);verify(users).saveAndFlush(captor.capture());assertThat(captor.getValue().role).isEqualTo("STUDENT");assertThat(captor.getValue().email).isEqualTo("student@example.com");}
}
