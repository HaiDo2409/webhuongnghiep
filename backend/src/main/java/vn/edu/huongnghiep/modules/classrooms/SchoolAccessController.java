package vn.edu.huongnghiep.modules.classrooms;

import java.net.URI;
import java.util.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import vn.edu.huongnghiep.modules.auth.CurrentActor;
import vn.edu.huongnghiep.shared.*;

@RestController
public class SchoolAccessController {
    private final JdbcTemplate jdbc;private final CurrentActor actor;private final AuditService audit;
    public SchoolAccessController(JdbcTemplate jdbc,CurrentActor actor,AuditService audit){this.jdbc=jdbc;this.actor=actor;this.audit=audit;}
    public record Approval(@NotBlank @Email @Size(max=320) String email,@NotBlank @Size(max=100) String displayName,UUID userId,boolean enabled){}
    public record Approvals(@NotEmpty @Size(max=500) List<@Valid Approval> accounts){}
    public record Form(@Size(max=2000) String url,boolean noEmailConfirmed){}
    public record Source(@NotBlank @Size(max=2000) String url,@Min(2026) @Max(2026) int year,boolean verified){}
    private static URI url(String value){try {var u=URI.create(value);if(!"https".equals(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null)throw new IllegalArgumentException();return u;}catch(Exception e){throw ApiException.invalid("Cần đường dẫn HTTPS hợp lệ.");}}
    @GetMapping("/api/admin/google-accounts") Object approvals(){actor.admin();return jdbc.queryForList("select a.*,u.local_username from approved_google_accounts a left join app_users u on u.id=a.user_id order by a.email");}
    @PutMapping("/api/admin/google-accounts") @Transactional void approvals(@Valid @RequestBody Approvals request){
        var admin=actor.admin();Set<String> seen=new HashSet<>();
        for(var a:request.accounts()){
            String email=a.email().strip().toLowerCase(Locale.ROOT);if(!seen.add(email))throw ApiException.invalid("Danh sách có email trùng nhau.");
            if(a.userId()!=null&&!Boolean.TRUE.equals(jdbc.queryForObject("select exists(select 1 from app_users where id=?)",Boolean.class,a.userId())))throw ApiException.invalid("Tài khoản cần liên kết không tồn tại.");
            var previous=jdbc.queryForList("select user_id from approved_google_accounts where email=? for update",email);
            UUID bound=previous.isEmpty()?null:(UUID)previous.getFirst().get("user_id");
            if(bound!=null&&a.userId()!=null&&!bound.equals(a.userId()))throw ApiException.invalid("Email đã liên kết tài khoản khác. Không chuyển lịch sử giữa học sinh.");
            UUID target=bound!=null?bound:a.userId();
            jdbc.update("insert into approved_google_accounts(email,display_name,user_id,enabled) values(?,?,?,?) on conflict(email) do update set display_name=excluded.display_name,user_id=excluded.user_id,enabled=excluded.enabled",email,a.displayName().strip(),target,a.enabled());
        }audit.record(admin.id,"GOOGLE_ALLOWLIST_UPDATED",Integer.toString(request.accounts().size()));
    }
    @GetMapping("/api/parent-resources") Object form(){var row=jdbc.queryForMap("select form_url,no_email_confirmed from parent_resources where id=1");return Map.of("formUrl",Boolean.TRUE.equals(row.get("no_email_confirmed"))?Objects.toString(row.get("form_url"),""):"");}
    @GetMapping("/api/admin/parent-resources") Object adminForm(){actor.admin();return jdbc.queryForMap("select form_url,no_email_confirmed from parent_resources where id=1");}
    @PutMapping("/api/admin/parent-resources") @Transactional void form(@Valid @RequestBody Form form){
        var admin=actor.admin();String value=Objects.toString(form.url(),"").strip();
        if(!value.isEmpty()){var u=url(value);if(!u.getHost().equals("forms.gle")&&!(u.getHost().equals("docs.google.com")&&u.getPath().startsWith("/forms/")))throw ApiException.invalid("Chỉ dùng liên kết Google Forms.");}
        jdbc.update("update parent_resources set form_url=?,no_email_confirmed=? where id=1",value,form.noEmailConfirmed());audit.record(admin.id,"PARENT_FORM_UPDATED","1");
    }
    @GetMapping("/api/schools/{id}/admission-plan") Object source(@PathVariable UUID id){var rows=jdbc.queryForList("select admission_plan_url url,admission_plan_year AS \"year\",admission_plan_verified verified from schools where id=? and active",id);if(rows.isEmpty())throw ApiException.missing();return rows.getFirst();}
    @GetMapping("/api/admin/schools/{id}/admission-plan") Object adminSource(@PathVariable UUID id){actor.admin();var rows=jdbc.queryForList("select admission_plan_url url,admission_plan_year AS \"year\",admission_plan_verified verified from schools where id=?",id);if(rows.isEmpty())throw ApiException.missing();return rows.getFirst();}
    @PutMapping("/api/admin/schools/{id}/admission-plan") @Transactional void source(@PathVariable UUID id,@Valid @RequestBody Source source){var admin=actor.admin();url(source.url());if(jdbc.update("update schools set admission_plan_url=?,admission_plan_year=?,admission_plan_verified=?,revision=revision+1 where id=?",source.url(),source.year(),source.verified(),id)!=1)throw ApiException.missing();audit.record(admin.id,"ADMISSION_PLAN_UPDATED",id);}
}
