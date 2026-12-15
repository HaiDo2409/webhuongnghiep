package vn.edu.huongnghiep.modules.classrooms;

import java.security.SecureRandom;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.fasterxml.jackson.databind.ObjectMapper;
import vn.edu.huongnghiep.modules.auth.CurrentActor;
import vn.edu.huongnghiep.shared.*;

@Service
@Transactional(readOnly=true)
public class ClassroomService {
    private final JdbcTemplate jdbc; private final CurrentActor actor; private final AuditService audit; private final ObjectMapper mapper;
    public ClassroomService(JdbcTemplate jdbc,CurrentActor actor,AuditService audit,ObjectMapper mapper){this.jdbc=jdbc;this.actor=actor;this.audit=audit;this.mapper=mapper;}
    private void forbidden(){throw new ApiException(HttpStatus.FORBIDDEN,"Bạn không được phân công lớp này.");}
    public void access(UUID classroom){
        var user=actor.require();
        if("ADMIN".equals(user.role))return;
        if(!"TEACHER".equals(user.role)||!Boolean.TRUE.equals(jdbc.queryForObject("select exists(select 1 from classroom_teachers t join classrooms c on c.id=t.classroom_id where t.classroom_id=? and t.user_id=? and c.active)",Boolean.class,classroom,user.id)))forbidden();
    }
    public List<Map<String,Object>> classes(){
        var u=actor.require();
        if("ADMIN".equals(u.role))return jdbc.queryForList("select * from classrooms order by academic_year desc,name");
        if(!"TEACHER".equals(u.role))forbidden();
        return jdbc.queryForList("select c.* from classrooms c join classroom_teachers t on t.classroom_id=c.id where t.user_id=? and c.active order by c.name",u.id);
    }
    @Transactional public UUID create(String name,String year){
        var admin=actor.admin();UUID id=UUID.randomUUID();byte[] bytes=new byte[9];new SecureRandom().nextBytes(bytes);
        jdbc.update("insert into classrooms(id,name,academic_year,join_code) values(?,?,?,?)",id,name.strip(),year.strip(),HexFormat.of().formatHex(bytes).toUpperCase(Locale.ROOT));
        audit.record(admin.id,"CLASSROOM_CREATED",id);return id;
    }
    @Transactional public void assign(UUID classroom,UUID teacher,boolean assigned){
        var admin=actor.admin();
        if(!Boolean.TRUE.equals(jdbc.queryForObject("select exists(select 1 from app_users where id=? and role='TEACHER' and active)",Boolean.class,teacher)))throw ApiException.invalid("Chọn tài khoản giáo viên đang hoạt động.");
        if(assigned)jdbc.update("insert into classroom_teachers(classroom_id,user_id) values(?,?) on conflict do nothing",classroom,teacher);
        else jdbc.update("delete from classroom_teachers where classroom_id=? and user_id=?",classroom,teacher);
        audit.record(admin.id,assigned?"TEACHER_ASSIGNED":"TEACHER_UNASSIGNED",classroom+":"+teacher);
    }
    public Object teachers(UUID classroom){access(classroom);return jdbc.queryForList("select u.id,u.display_name from classroom_teachers t join app_users u on u.id=t.user_id where t.classroom_id=?",classroom);}
    @Transactional public void active(UUID classroom,boolean active){var admin=actor.admin();jdbc.update("update classrooms set active=? where id=?",active,classroom);audit.record(admin.id,"CLASSROOM_STATUS_CHANGED",classroom);}
    @Transactional public void rotate(UUID classroom){var admin=actor.admin();jdbc.update("update classrooms set join_code=? where id=?",UUID.randomUUID().toString().replace("-","").substring(0,18).toUpperCase(Locale.ROOT),classroom);audit.record(admin.id,"CLASSROOM_CODE_ROTATED",classroom);}
    public Object myClasses(){return jdbc.queryForList("select c.id,c.name,c.academic_year,m.status,c.active from classroom_memberships m join classrooms c on c.id=m.classroom_id where m.user_id=? order by c.academic_year desc,c.name",actor.require().id);}
    @Transactional public void join(String code){
        var u=actor.require();if(!"STUDENT".equals(u.role))throw ApiException.invalid("Chỉ học sinh gửi yêu cầu vào lớp.");
        var ids=jdbc.queryForList("select id from classrooms where join_code=? and active=true for update",UUID.class,code.strip().toUpperCase(Locale.ROOT));
        if(ids.isEmpty())throw ApiException.invalid("Mã lớp không đúng hoặc lớp đã ngừng nhận học sinh.");
        jdbc.update("insert into classroom_memberships(classroom_id,user_id,status) values(?,?,'PENDING') on conflict(classroom_id,user_id) do nothing",ids.getFirst(),u.id);
    }
    private void page(int page){if(page<0||page>100000)throw ApiException.invalid("Trang không hợp lệ.");}
    public Object members(UUID classroom,int page){access(classroom);page(page);return Map.of("items",jdbc.queryForList("select u.id,u.display_name,m.status,m.requested_at,count(r.id) as attempts from classroom_memberships m join app_users u on u.id=m.user_id left join quiz_results r on r.user_id=u.id and r.deleted_at is null and m.status='APPROVED' where m.classroom_id=? and u.role='STUDENT' group by u.id,u.display_name,m.status,m.requested_at order by m.status,m.requested_at,u.id limit 20 offset ?",classroom,page*20),"total",jdbc.queryForObject("select count(*) from classroom_memberships m join app_users u on u.id=m.user_id where m.classroom_id=? and u.role='STUDENT'",Long.class,classroom),"page",page);}
    @Transactional public void review(UUID classroom,UUID student,String status){
        access(classroom);var u=actor.require();
        int changed=jdbc.update("update classroom_memberships set status=?,reviewed_by=?,reviewed_at=now() where classroom_id=? and user_id=? and exists(select 1 from app_users where id=? and role='STUDENT')",status,u.id,classroom,student,student);
        if(changed!=1)throw ApiException.missing();audit.record(u.id,"CLASSROOM_MEMBERSHIP_"+status,classroom+":"+student);
    }
    public Object overview(UUID classroom){
        access(classroom);
        String cohort="with cohort as (select m.user_id from classroom_memberships m join app_users u on u.id=m.user_id where m.classroom_id=? and m.status='APPROVED' and u.role='STUDENT'), attempts as (select r.*,v.quiz_type,row_number() over(partition by r.user_id,v.quiz_type order by r.created_at desc,r.id desc) rn from quiz_results r join cohort c on c.user_id=r.user_id join quiz_versions v on v.id=r.quiz_version_id where r.deleted_at is null) ";
        var counts=jdbc.queryForMap(cohort+"select (select count(*) from cohort) students,count(distinct user_id) completed,count(*) attempts from attempts",classroom);
        var dimensions=jdbc.queryForList(cohort+", scores as (select a.quiz_type,a.id,d.key code,d.value::numeric score from attempts a cross join lateral jsonb_each_text(a.normalized_scores) d where a.rn=1), ranked as (select *,rank() over(partition by id order by score desc) position from scores) select quiz_type,code,round(avg(score),1) average,count(*) observations,count(*) filter(where position=1) top_count from ranked group by quiz_type,code order by quiz_type,code",classroom);
        return Map.of("counts",counts,"dimensions",dimensions);
    }
    public Object results(UUID classroom,UUID student,int page){
        access(classroom);page(page);
        if(!Boolean.TRUE.equals(jdbc.queryForObject("select exists(select 1 from classroom_memberships m join app_users u on u.id=m.user_id where m.classroom_id=? and m.user_id=? and m.status='APPROVED' and u.role='STUDENT')",Boolean.class,classroom,student)))throw ApiException.missing();
        var results=jdbc.query("select r.id,r.quiz_version_id,r.created_at,r.scores,r.normalized_scores,v.quiz_type,v.version,v.title from quiz_results r join quiz_versions v on v.id=r.quiz_version_id where r.user_id=? and r.deleted_at is null order by r.created_at desc,r.id desc limit 20 offset ?",(rs,n)->{
            try {var normalized=mapper.readTree(rs.getString("normalized_scores"));List<String> top=new ArrayList<>();normalized.fieldNames().forEachRemaining(top::add);top.sort(Comparator.comparingDouble((String code)->normalized.path(code).asDouble()).reversed());return Map.of("topCodes",top.stream().limit(3).toList(),"id",rs.getObject("id"),"quizVersionId",rs.getObject("quiz_version_id"),"createdAt",rs.getTimestamp("created_at").toInstant(),"scores",mapper.readTree(rs.getString("scores")),"normalizedScores",mapper.readTree(rs.getString("normalized_scores")),"type",rs.getString("quiz_type"),"version",rs.getInt("version"),"title",rs.getString("title"));}catch(java.io.IOException e){throw new IllegalStateException(e);}
        },student,page*20);
        return Map.of("items",results,"total",jdbc.queryForObject("select count(*) from quiz_results where user_id=? and deleted_at is null",Long.class,student),"page",page);
    }
}
