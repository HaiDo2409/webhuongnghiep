package vn.edu.huongnghiep.modules.feedback;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.edu.huongnghiep.modules.auth.CurrentActor;
import vn.edu.huongnghiep.shared.ApiException;

@RestController
public class FeedbackController {
    private final JdbcTemplate jdbc;
    private final CurrentActor actor;
    public FeedbackController(JdbcTemplate jdbc,CurrentActor actor){this.jdbc=jdbc;this.actor=actor;}
    public record Question(@NotBlank @Size(max=160) String subject,@NotBlank @Size(max=4000) String question) {}
    public record Answer(@NotBlank @Size(max=4000) String answer) {}
    private int offset(int page){if(page<0||page>100000)throw ApiException.invalid("Trang không hợp lệ.");return page*20;}
    @GetMapping("/api/me/questions")
    public Object mine(@RequestParam(defaultValue="0") int page){
        var user=actor.require();
        return jdbc.queryForList("select id,subject,question,created_at,answer,answered_at from feedback_questions where user_id=? order by created_at desc,id limit 21 offset ?",user.id,offset(page));
    }
    @org.springframework.transaction.annotation.Transactional
    @PostMapping("/api/me/questions")
    public Object create(@Valid @RequestBody Question request){
        var user=actor.require();UUID id=UUID.randomUUID();
        jdbc.queryForList("select id from app_users where id=? for update",user.id);
        jdbc.update("insert into feedback_questions(id,user_id,subject,question) values (?,?,?,?)",id,user.id,request.subject().strip(),request.question().strip());
        jdbc.update("insert into feedback_messages(id,user_id,sender_id,sender_role,body,legacy_subject,created_at) select md5(id::text||':question')::uuid,user_id,user_id,'USER',question,subject,created_at from feedback_questions where id=?",id);
        return Map.of("id",id);
    }
    @GetMapping("/api/admin/questions")
    public Object inbox(@RequestParam(defaultValue="PENDING") String status,@RequestParam(defaultValue="0") int page){
        actor.admin();if(!Set.of("PENDING","ANSWERED").contains(status))throw ApiException.invalid("Trạng thái không hợp lệ.");
        return jdbc.queryForList("select q.id,q.subject,q.question,q.created_at,q.answer,q.answered_at,u.display_name from feedback_questions q join app_users u on u.id=q.user_id where (q.answer is null)=? order by q.created_at desc,q.id limit 21 offset ?",status.equals("PENDING"),offset(page));
    }
    @org.springframework.transaction.annotation.Transactional
    @PostMapping("/api/admin/questions/{id}/answer")
    public Object answer(@PathVariable UUID id,@Valid @RequestBody Answer request){
        var admin=actor.admin();
        jdbc.queryForList("select u.id from app_users u join feedback_questions q on q.user_id=u.id where q.id=? for update of u",id);
        if(jdbc.update("update feedback_questions set answer=?,answered_by=?,answered_at=now() where id=? and answer is null",request.answer().strip(),admin.id,id)!=1)
            throw new ApiException(HttpStatus.CONFLICT,"Câu hỏi đã được trả lời hoặc không còn tồn tại. Hãy tải lại danh sách.");
        jdbc.update("insert into feedback_messages(id,user_id,sender_id,sender_role,body,created_at) select md5(id::text||':answer')::uuid,user_id,answered_by,'ADMIN',answer,answered_at from feedback_questions where id=?",id);
        return Map.of("saved",true);
    }
}
