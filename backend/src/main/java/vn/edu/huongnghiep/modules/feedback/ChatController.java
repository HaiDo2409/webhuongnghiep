package vn.edu.huongnghiep.modules.feedback;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import vn.edu.huongnghiep.modules.auth.CurrentActor;
import vn.edu.huongnghiep.shared.ApiException;

@RestController
public class ChatController {
    private final JdbcTemplate jdbc; private final CurrentActor actor;
    public ChatController(JdbcTemplate jdbc,CurrentActor actor){this.jdbc=jdbc;this.actor=actor;}
    public record Message(@NotBlank @Size(max=4000) String body,@NotNull UUID requestId) {}
    public record Read(@Min(1) long throughSeq) {}
    public record Workflow(@NotNull String status,@Min(1) long revision,@Min(1) long throughSeq) {}
    // Hiding is private to each admin; only a later USER message makes it visible again.
    private static final String VISIBLE="(coalesce(r.hidden_through_seq,0)=0 or exists(select 1 from feedback_messages fresh where fresh.user_id=c.user_id and fresh.sender_role='USER' and fresh.seq>r.hidden_through_seq))";
    private static final Set<String> STATES=Set.of("NEW","IN_PROGRESS","RESOLVED");
    private Map<String,Object> metadata(UUID owner,UUID admin) {
        var rows=jdbc.queryForList("select c.status,c.revision,c.last_seq,(select count(*) from feedback_messages m where m.user_id=c.user_id and m.sender_role='USER' and m.seq>coalesce(r.read_seq,0)) as unread_count from feedback_conversations c left join feedback_chat_reads r on r.user_id=c.user_id and r.admin_id=? where c.user_id=?",admin,owner);
        return rows.isEmpty()?Map.of("status","NEW","revision",0,"last_seq",0,"unread_count",0):rows.getFirst();
    }
    @Transactional
    @PostMapping("/api/admin/chat/{owner}/read") public Object read(@PathVariable UUID owner,@Valid @RequestBody Read request){
        var admin=actor.admin();exists(owner);
        if(!Boolean.TRUE.equals(jdbc.queryForObject("select exists(select 1 from feedback_messages where user_id=? and seq=?)",Boolean.class,owner,request.throughSeq())))throw ApiException.invalid("Mốc đọc không thuộc hội thoại.");
        jdbc.update("insert into feedback_chat_reads(admin_id,user_id,read_seq) values(?,?,?) on conflict(admin_id,user_id) do update set read_seq=greatest(feedback_chat_reads.read_seq,excluded.read_seq)",admin.id,owner,request.throughSeq());
        return metadata(owner,admin.id);
    }
    @Transactional
    @PostMapping("/api/admin/chat/{owner}/hide") public Object hide(@PathVariable UUID owner,@Valid @RequestBody Read request){
        var admin=actor.admin();
        // Use the same lock as sending so a new message cannot be swallowed by hiding.
        if(jdbc.queryForList("select id from app_users where id=? for update",owner).isEmpty())throw ApiException.missing();
        var rows=jdbc.queryForList("select last_seq from feedback_conversations where user_id=?",owner);
        if(rows.isEmpty())throw ApiException.missing();
        if(((Number)rows.getFirst().get("last_seq")).longValue()!=request.throughSeq())throw new ApiException(HttpStatus.CONFLICT,"Có tin nhắn mới. Hãy xem lại trước khi ẩn cuộc trò chuyện.");
        jdbc.update("insert into feedback_chat_reads(admin_id,user_id,hidden_through_seq) values(?,?,?) on conflict(admin_id,user_id) do update set hidden_through_seq=greatest(feedback_chat_reads.hidden_through_seq,excluded.hidden_through_seq)",admin.id,owner,request.throughSeq());
        return Map.of("hidden",true);
    }
    @Transactional
    @PostMapping("/api/admin/chat/{owner}/status") public Object status(@PathVariable UUID owner,@Valid @RequestBody Workflow request){
        var admin=actor.admin();if(!STATES.contains(request.status()))throw ApiException.invalid("Trạng thái xử lý không hợp lệ.");
        if(jdbc.queryForList("select id from app_users where id=? for update",owner).isEmpty())throw ApiException.missing();
        if(jdbc.update("update feedback_conversations set status=?,revision=revision+1 where user_id=? and revision=? and last_seq<=?",request.status(),owner,request.revision(),request.throughSeq())!=1)throw new ApiException(HttpStatus.CONFLICT,"Hội thoại vừa có thay đổi. Hãy xem tin mới trước khi đổi trạng thái.");
        return metadata(owner,admin.id);
    }
    @GetMapping("/api/admin/chat/summary") public Object summary(){
        var admin=actor.admin();return jdbc.queryForMap("with visible as (select c.*,coalesce(r.read_seq,0) as read_seq from feedback_conversations c left join feedback_chat_reads r on r.user_id=c.user_id and r.admin_id=? where "+VISIBLE+") select (select count(*) from feedback_messages m join visible v on v.user_id=m.user_id where m.sender_role='USER' and m.seq>v.read_seq) as unread_count,count(*) filter(where status='NEW') as new_count,count(*) filter(where status='IN_PROGRESS') as in_progress_count,count(*) filter(where status='RESOLVED') as resolved_count from visible",admin.id);
    }
    private static final String FIELDS="seq,id,user_id,sender_id,sender_role,body,legacy_subject,created_at";
    private Map<String,Object> messages(UUID owner,Long before,Long after){
        if((before!=null&&before<1)||(after!=null&&after<0)||(before!=null&&after!=null))throw ApiException.invalid("Mốc tin nhắn không hợp lệ.");
        String condition=after!=null?" and seq>?":before!=null?" and seq<?":"";
        List<Object> args=new ArrayList<>();args.add(owner);if(after!=null)args.add(after);else if(before!=null)args.add(before);
        var rows=new ArrayList<>(jdbc.queryForList("select "+FIELDS+" from feedback_messages where user_id=?"+condition+" order by seq "+(after!=null?"asc limit 100":"desc limit 51"),args.toArray()));
        boolean more=after==null&&rows.size()>50;if(more)rows.removeLast();if(after==null)Collections.reverse(rows);
        return Map.of("messages",rows,"hasMore",more);
    }
    @GetMapping("/api/me/chat/messages") public Object mine(@RequestParam(required=false) Long before,@RequestParam(required=false) Long after){return messages(actor.require().id,before,after);}
    @GetMapping("/api/admin/chat/{owner}/messages") public Object history(@PathVariable UUID owner,@RequestParam(required=false) Long before,@RequestParam(required=false) Long after){var admin=actor.admin();exists(owner);var response=new HashMap<String,Object>(messages(owner,before,after));response.put("conversation",metadata(owner,admin.id));return response;}
    private void exists(UUID owner){if(!Boolean.TRUE.equals(jdbc.queryForObject("select exists(select 1 from app_users where id=?)",Boolean.class,owner)))throw ApiException.missing();}
    @GetMapping("/api/admin/chat/conversations") public Object conversations(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="") String q,@RequestParam(defaultValue="ALL") String status){
        var admin=actor.admin();if(page<0||page>100000||q.length()>100||!Set.of("ALL","PENDING","UNREAD","NEW","IN_PROGRESS","RESOLVED").contains(status))throw ApiException.invalid("Bộ lọc hội thoại không hợp lệ.");
        return jdbc.queryForList("select u.id,u.display_name,m.body,m.created_at,m.sender_role,c.status,c.revision,c.last_seq,unread.n as unread_count from feedback_conversations c join app_users u on u.id=c.user_id join feedback_messages m on m.seq=c.last_seq left join feedback_chat_reads r on r.user_id=c.user_id and r.admin_id=? cross join lateral (select count(*) as n from feedback_messages msg where msg.user_id=c.user_id and msg.sender_role='USER' and msg.seq>coalesce(r.read_seq,0)) unread where "+VISIBLE+" and u.display_name ilike ? and (?='ALL' or (?='PENDING' and m.sender_role='USER') or (?='UNREAD' and unread.n>0) or c.status=?) order by c.last_seq desc,u.id limit 21 offset ?",admin.id,"%"+q+"%",status,status,status,status,page*20);
    }
    @Transactional
    @PostMapping("/api/me/chat/messages") public Object sendMine(@Valid @RequestBody Message request){var user=actor.require();return send(user.id,user.id,"USER",request);}
    @Transactional
    @PostMapping("/api/admin/chat/{owner}/messages") public Object reply(@PathVariable UUID owner,@Valid @RequestBody Message request){return send(owner,actor.admin().id,"ADMIN",request);}
    private Object send(UUID owner,UUID sender,String role,Message request){
        // Serialize a conversation so committed sequence cursors cannot skip concurrent sends.
        if(jdbc.queryForList("select id from app_users where id=? for update",owner).isEmpty())throw ApiException.missing();
        var previous=jdbc.queryForList("select "+FIELDS+" from feedback_messages where sender_id=? and request_id=?",sender,request.requestId());
        if(!previous.isEmpty()) {
            if(!owner.equals(previous.getFirst().get("user_id"))||!request.body().strip().equals(previous.getFirst().get("body")))throw ApiException.invalid("Mã gửi tin đã được sử dụng. Hãy gửi lại tin mới.");
            return previous.getFirst();
        }
        UUID id=UUID.randomUUID();jdbc.update("insert into feedback_messages(id,user_id,sender_id,sender_role,body,request_id) values(?,?,?,?,?,?)",id,owner,sender,role,request.body().strip(),request.requestId());
        return jdbc.queryForMap("select "+FIELDS+" from feedback_messages where id=?",id);
    }
}
