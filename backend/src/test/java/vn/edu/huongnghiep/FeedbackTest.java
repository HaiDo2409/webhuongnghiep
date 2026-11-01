package vn.edu.huongnghiep;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import vn.edu.huongnghiep.modules.auth.CurrentActor;
import vn.edu.huongnghiep.modules.feedback.FeedbackController;
import vn.edu.huongnghiep.infrastructure.persistence.UserEntity;
import vn.edu.huongnghiep.shared.ApiException;
import java.util.UUID;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;
class FeedbackTest {
 JdbcTemplate jdbc=mock(JdbcTemplate.class); CurrentActor actor=mock(CurrentActor.class);
 FeedbackController api=new FeedbackController(jdbc,actor);
 UserEntity user(){var u=new UserEntity();u.id=UUID.randomUUID();return u;}
 @Test void guestsCannotSendOrRead(){when(actor.require()).thenThrow(new ApiException(HttpStatus.UNAUTHORIZED,"login"));assertThatThrownBy(()->api.mine(0)).isInstanceOf(ApiException.class);assertThatThrownBy(()->api.create(new FeedbackController.Question("a","b"))).isInstanceOf(ApiException.class);verifyNoInteractions(jdbc);}
 @Test void inboxAndReplyRequireAdmin(){when(actor.admin()).thenThrow(new ApiException(HttpStatus.FORBIDDEN,"admin"));assertThatThrownBy(()->api.inbox("PENDING",0)).isInstanceOf(ApiException.class);assertThatThrownBy(()->api.answer(UUID.randomUUID(),new FeedbackController.Answer("a"))).isInstanceOf(ApiException.class);verifyNoInteractions(jdbc);}
 @Test void ownerScopeAlwaysUsesAuthenticatedUser(){var u=user();when(actor.require()).thenReturn(u);api.mine(0);verify(jdbc).queryForList(contains("where user_id=?"),eq(u.id),eq(0));}
 @Test void duplicateAnswerCannotOverwrite(){when(actor.admin()).thenReturn(user());assertThatThrownBy(()->api.answer(UUID.randomUUID(),new FeedbackController.Answer("reply"))).isInstanceOfSatisfying(ApiException.class,e->assertThat(e.status).isEqualTo(HttpStatus.CONFLICT));}
 @Test void replyIsBoundToAdminAndQuestion(){var u=user();var id=UUID.randomUUID();when(actor.admin()).thenReturn(u);when(jdbc.update(anyString(),eq("reply"),eq(u.id),eq(id))).thenReturn(1);api.answer(id,new FeedbackController.Answer(" reply "));verify(jdbc).update(contains("and answer is null"),eq("reply"),eq(u.id),eq(id));}
 @Test void whitespaceAndOversizedRequestsRejected(){try(var factory=jakarta.validation.Validation.buildDefaultValidatorFactory()){var v=factory.getValidator();assertThat(v.validate(new FeedbackController.Question(" ","x"))).isNotEmpty();assertThat(v.validate(new FeedbackController.Answer(" "))).isNotEmpty();assertThat(v.validate(new FeedbackController.Answer("x".repeat(4001)))).isNotEmpty();}}
}
