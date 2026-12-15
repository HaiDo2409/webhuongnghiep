package vn.edu.huongnghiep.modules.admissions.rules;
import java.util.*;import java.math.BigDecimal;import java.time.Instant;
import com.fasterxml.jackson.databind.*;import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.http.HttpStatus;import org.springframework.transaction.annotation.Transactional;import org.springframework.web.bind.annotation.*;
import vn.edu.huongnghiep.modules.auth.CurrentActor;import vn.edu.huongnghiep.shared.*;import vn.edu.huongnghiep.infrastructure.persistence.*;
import static vn.edu.huongnghiep.modules.admissions.rules.AdmissionRuleEngine.*;
@RestController
public class AdmissionRuleController {
 private final JdbcTemplate jdbc;private final ObjectMapper mapper;private final CurrentActor actor;private final AuditService audit;private final RecommendationRunRepository runs;
 public AdmissionRuleController(JdbcTemplate jdbc,ObjectMapper mapper,CurrentActor actor,AuditService audit,RecommendationRunRepository runs){this.jdbc=jdbc;this.mapper=mapper;this.actor=actor;this.audit=audit;this.runs=runs;}
 public record Save(Long revision,Definition definition){} public record Calculation(UUID ruleId,long revision,Map<String,BigDecimal> values){}
 private ObjectNode row(java.sql.ResultSet r,int i)throws java.sql.SQLException{var n=mapper.createObjectNode();n.put("id",r.getString("id"));n.put("revision",r.getLong("revision"));n.put("status",r.getString("status"));n.put("schoolName",r.getString("school_name"));try{n.set("definition",mapper.readTree(r.getString("definition")));}catch(Exception e){throw new IllegalStateException(e);}return n;}
 private static final String SELECT="select r.*,s.name as school_name from admission_score_rules r join schools s on s.id=r.school_id ";
 private ObjectNode find(UUID id,boolean admin){var rows=jdbc.query(SELECT+"where r.id=?"+(admin?"":" and r.status='PUBLISHED' and s.active=true"),this::row,id);if(rows.isEmpty())throw ApiException.missing();return rows.getFirst();}
 @GetMapping("/api/admin/admission-rules") public Object adminList(){actor.admin();return jdbc.query(SELECT+"order by r.created_at desc,r.id",this::row);}
 @GetMapping("/api/admissions/custom-rules") public Object list(){return jdbc.query(SELECT+"where r.status='PUBLISHED' and s.active=true order by r.admission_year desc,s.name,r.name",this::row);}
 private Definition definition(ObjectNode n){return mapper.convertValue(n.get("definition"),Definition.class);}
 @PostMapping("/api/admin/admission-rules/test") public Object test(@RequestBody Definition d){actor.admin();return AdmissionRuleEngine.test(d);}
 @PostMapping("/api/admin/admission-rules") @Transactional public Object create(@RequestBody Save in){return save(null,in);}
 @PutMapping("/api/admin/admission-rules/{id}") @Transactional public Object update(@PathVariable UUID id,@RequestBody Save in){return save(id,in);}
 private Object save(UUID id,Save in){var user=actor.admin();if(in==null)throw ApiException.invalid("Thiếu cấu hình.");var d=in.definition();AdmissionRuleEngine.validate(d);
  if(!Boolean.TRUE.equals(jdbc.queryForObject("select exists(select 1 from schools where id=?)",Boolean.class,d.schoolId())))throw ApiException.invalid("Trường không tồn tại.");
  if(id==null){id=UUID.randomUUID();jdbc.update("insert into admission_score_rules(id,school_id,method,admission_year,name,definition) values(?,?,?,?,?,?::jsonb)",id,d.schoolId(),d.method(),d.year(),d.name().strip(),mapper.valueToTree(d).toString());}
  else{locked(id,in.revision());if(!find(id,true).path("status").asText().equals("DRAFT"))throw ApiException.invalid("Bản đã công khai/lưu trữ được giữ nguyên. Sao chép thành nháp mới để sửa.");jdbc.update("update admission_score_rules set school_id=?,method=?,admission_year=?,name=?,definition=?::jsonb,revision=revision+1 where id=?",d.schoolId(),d.method(),d.year(),d.name().strip(),mapper.valueToTree(d).toString(),id);}
  audit.record(user.id,"ADMISSION_RULE_SAVED",id);return find(id,true);
 }
 private void locked(UUID id,Long revision){var rows=jdbc.queryForList("select revision from admission_score_rules where id=? for update",id);if(rows.isEmpty())throw ApiException.missing();if(revision==null||((Number)rows.getFirst().get("revision")).longValue()!=revision)throw new ApiException(HttpStatus.CONFLICT,"Cấu hình đã thay đổi. Hãy tải lại trước khi lưu.");}
 @PostMapping("/api/admin/admission-rules/{id}/publish") @Transactional public Object publish(@PathVariable UUID id,@RequestParam long revision){var user=actor.admin();jdbc.execute("select pg_advisory_xact_lock(72601322)");locked(id,revision);var n=find(id,true);if(!n.path("status").asText().equals("DRAFT"))throw ApiException.invalid("Chỉ công khai bản nháp.");var d=definition(n);AdmissionRuleEngine.test(d);
  if(!Boolean.TRUE.equals(jdbc.queryForObject("select active from schools where id=? for update",Boolean.class,d.schoolId())))throw ApiException.invalid("Trường đang ẩn. Khôi phục trường trước khi công khai.");
  jdbc.update("update admission_score_rules set status='ARCHIVED',revision=revision+1 where school_id=? and method=? and admission_year=? and lower(name)=lower(?) and status='PUBLISHED'",d.schoolId(),d.method(),d.year(),d.name().strip());jdbc.update("update admission_score_rules set status='PUBLISHED',published_at=now(),revision=revision+1 where id=?",id);audit.record(user.id,"ADMISSION_RULE_PUBLISHED",id);return find(id,true);
 }
 @PostMapping("/api/admin/admission-rules/{id}/archive") @Transactional public Object archive(@PathVariable UUID id,@RequestParam long revision){var user=actor.admin();locked(id,revision);jdbc.update("update admission_score_rules set status='ARCHIVED',revision=revision+1 where id=?",id);audit.record(user.id,"ADMISSION_RULE_ARCHIVED",id);return find(id,true);}
 @PostMapping("/api/admissions/custom-calculate") @Transactional public Object calculate(@RequestBody Calculation in){if(in==null||in.ruleId()==null)throw ApiException.invalid("Chọn cấu hình tính điểm.");var rule=find(in.ruleId(),false);if(rule.path("revision").asLong()!=in.revision())throw new ApiException(HttpStatus.CONFLICT,"Trường đã cập nhật công thức. Hãy chọn lại cấu hình và nhập điểm.");var result=AdmissionRuleEngine.calculate(definition(rule),in.values());var user=actor.optional();if(user!=null){var run=new RecommendationRunEntity();run.id=UUID.randomUUID();run.userId=user.id;run.createdAt=Instant.now();run.algorithmVersion="custom-admission-rule-v1";run.inputSnapshot=mapper.valueToTree(Map.of("rule",rule,"values",in.values()));run.resultSnapshot=mapper.valueToTree(result);runs.save(run);}return Map.of("rule",rule,"result",result);}
}
