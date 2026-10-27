package vn.edu.huongnghiep.modules.statistics;

import com.fasterxml.jackson.databind.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.huongnghiep.modules.auth.CurrentActor;
import vn.edu.huongnghiep.modules.quizzes.domain.HollandScoringStrategy;
import vn.edu.huongnghiep.modules.quizzes.domain.MIScoringStrategy;
import vn.edu.huongnghiep.shared.ApiException;

@Service
@Transactional(readOnly=true)
public class StudentStatisticsService {
    private final JdbcTemplate jdbc; private final CurrentActor actor; private final ObjectMapper mapper;
    private static final ZoneId ZONE=ZoneId.of("Asia/Ho_Chi_Minh");
    private static final Map<String,List<String>> DIMENSIONS=Map.of("HOLLAND",new HollandScoringStrategy().dimensions(),"MI",new MIScoringStrategy().dimensions());
    public StudentStatisticsService(JdbcTemplate jdbc,CurrentActor actor,ObjectMapper mapper){this.jdbc=jdbc;this.actor=actor;this.mapper=mapper;}
    public record Filter(String q,String educationLevel,String grade,String type,LocalDate from,LocalDate to,String mode){}
    private record Query(String sql,List<Object> args){}
    public record Student(UUID id,String displayName,String username,String educationLevel,String grade,boolean active,long attempts,long hollandAttempts,long miAttempts,Instant lastAttemptAt){}
    public record Page<T>(List<T> items,long total,int page,int size){}
    public record Dimension(String code,double average,long observations,long topCount,double topPercent){}
    public record Overview(long students,long completedStudents,long notCompletedStudents,long attempts,long hollandAttempts,long miAttempts,long samples,long hollandSamples,long miSamples,String mode,List<Dimension> holland,List<Dimension> mi){}
    public record Attempt(UUID id,UUID quizVersionId,String type,int version,String title,Instant createdAt,JsonNode scores,JsonNode normalizedScores,List<String> topCodes){}
    public record Detail(Student student,Page<Attempt> history){}

    private void validate(Filter f){
        if(f.q()!=null&&f.q().length()>200||f.educationLevel()!=null&&f.educationLevel().length()>255||f.grade()!=null&&f.grade().length()>50)throw ApiException.invalid("Bộ lọc quá dài.");
        if(!Set.of("ALL","HOLLAND","MI").contains(Objects.toString(f.type(),"ALL"))||!Set.of("LATEST","ALL").contains(Objects.toString(f.mode(),"LATEST")))throw ApiException.invalid("Loại bài hoặc cách thống kê không hợp lệ.");
        if(f.from()!=null&&f.to()!=null&&f.from().isAfter(f.to()))throw ApiException.invalid("Ngày bắt đầu không được sau ngày kết thúc.");
        for(var d:new LocalDate[]{f.from(),f.to()})if(d!=null&&(d.getYear()<2000||d.getYear()>2100))throw ApiException.invalid("Năm lọc cần trong khoảng 2000–2100.");
    }
    private void page(int page,int size){if(page<0||page>100000||size<1||size>50)throw ApiException.invalid("Phân trang không hợp lệ, tối đa 50 mục/trang.");}
    private String like(String q){return "%"+q.strip().replace("\\","\\\\").replace("%","\\%").replace("_","\\_")+"%";}
    private Query query(Filter f){
        validate(f);List<Object> args=new ArrayList<>();StringBuilder cohort=new StringBuilder("u.role='STUDENT'");
        if(f.q()!=null&&!f.q().isBlank()){cohort.append(" and (u.display_name ilike ? or u.local_username ilike ?)");args.add(like(f.q()));args.add(like(f.q()));}
        if(f.educationLevel()!=null&&!f.educationLevel().isBlank()){cohort.append(" and btrim(p.data->>'educationLevel')=?");args.add(f.educationLevel().strip());}
        if(f.grade()!=null&&!f.grade().isBlank()){cohort.append(" and btrim(p.data->>'grade')=?");args.add(f.grade().strip());}
        StringBuilder result=new StringBuilder("qr.deleted_at is null");
        if(f.type()!=null&&!f.type().equals("ALL")){result.append(" and v.quiz_type=?");args.add(f.type());}
        if(f.from()!=null){result.append(" and qr.created_at>=?");args.add(Timestamp.from(f.from().atStartOfDay(ZONE).toInstant()));}
        if(f.to()!=null){result.append(" and qr.created_at<?");args.add(Timestamp.from(f.to().plusDays(1).atStartOfDay(ZONE).toInstant()));}
        String sql="with cohort as (select u.id,u.display_name,coalesce(u.local_username,'') as username,u.active,coalesce(btrim(p.data->>'educationLevel'),'') as education_level,coalesce(btrim(p.data->>'grade'),'') as grade from app_users u left join student_profiles p on p.user_id=u.id where "+cohort+"), filtered as (select qr.id,qr.user_id,qr.quiz_version_id,qr.created_at,qr.normalized_scores,qr.scores,v.quiz_type,v.version,v.title,row_number() over(partition by qr.user_id,v.quiz_type order by qr.created_at desc,qr.id desc) as rn from quiz_results qr join cohort c on c.id=qr.user_id join quiz_versions v on v.id=qr.quiz_version_id where "+result+"), sampled as (select * from filtered"+("ALL".equals(f.mode())?"":" where rn=1")+") ";
        return new Query(sql,args);
    }
    public Overview overview(Filter f){
        actor.admin();var q=query(f);var counts=jdbc.queryForMap(q.sql()+"select (select count(*) from cohort) as students,(select count(distinct user_id) from filtered) as completed,(select count(*) from filtered) as attempts,(select count(*) from filtered where quiz_type='HOLLAND') as holland_attempts,(select count(*) from filtered where quiz_type='MI') as mi_attempts,(select count(*) from sampled) as samples,(select count(*) from sampled where quiz_type='HOLLAND') as holland_samples,(select count(*) from sampled where quiz_type='MI') as mi_samples",q.args().toArray());
        var rows=jdbc.queryForList(q.sql()+", dimensions as (select s.id,s.quiz_type,d.key as code,d.value::numeric as score from sampled s cross join lateral jsonb_each_text(s.normalized_scores) d), ranked as (select *,rank() over(partition by id order by score desc) as position from dimensions) select quiz_type,code,round(avg(score),1) as average,count(*) as observations,count(*) filter(where position=1) as top_count from ranked group by quiz_type,code",q.args().toArray());
        List<Dimension> holland=dimensions(rows,"HOLLAND",number(counts,"holland_samples")),mi=dimensions(rows,"MI",number(counts,"mi_samples"));
        long students=number(counts,"students"),completed=number(counts,"completed");
        return new Overview(students,completed,students-completed,number(counts,"attempts"),number(counts,"holland_attempts"),number(counts,"mi_attempts"),number(counts,"samples"),number(counts,"holland_samples"),number(counts,"mi_samples"),"ALL".equals(f.mode())?"ALL":"LATEST",holland,mi);
    }
    private long number(Map<String,Object> values,String key){return ((Number)values.get(key)).longValue();}
    private List<Dimension> dimensions(List<Map<String,Object>> rows,String type,long samples){
        List<Dimension> result=new ArrayList<>();for(String code:DIMENSIONS.get(type)){
            var row=rows.stream().filter(r->type.equals(r.get("quiz_type"))&&code.equals(r.get("code"))).findFirst().orElse(null);
            long top=row==null?0:number(row,"top_count");result.add(new Dimension(code,row==null?0:((Number)row.get("average")).doubleValue(),row==null?0:number(row,"observations"),top,samples==0?0:Math.round(top*1000.0/samples)/10.0));
        }return result;
    }
    public Page<Student> students(Filter f,int page,int size){
        actor.admin();page(page,size);var q=query(f);long total=jdbc.queryForObject(q.sql()+"select count(*) from cohort",Long.class,q.args().toArray());
        var args=new ArrayList<>(q.args());args.add(size);args.add(page*size);
        var items=jdbc.query(q.sql()+"select c.*,count(f.id) as attempts,count(f.id) filter(where f.quiz_type='HOLLAND') as holland_attempts,count(f.id) filter(where f.quiz_type='MI') as mi_attempts,max(f.created_at) as last_attempt from cohort c left join filtered f on f.user_id=c.id group by c.id,c.display_name,c.username,c.active,c.education_level,c.grade order by last_attempt desc nulls last,c.display_name,c.id limit ? offset ?",this::student,args.toArray());
        return new Page<>(items,total,page,size);
    }
    private Student student(ResultSet rs,int row)throws SQLException{var last=rs.getTimestamp("last_attempt");return new Student(rs.getObject("id",UUID.class),rs.getString("display_name"),rs.getString("username"),rs.getString("education_level"),rs.getString("grade"),rs.getBoolean("active"),rs.getLong("attempts"),rs.getLong("holland_attempts"),rs.getLong("mi_attempts"),last==null?null:last.toInstant());}
    public Object options(){
        actor.admin();return Map.of("educationLevels",jdbc.queryForList("select distinct btrim(p.data->>'educationLevel') as value from student_profiles p join app_users u on u.id=p.user_id where u.role='STUDENT' and nullif(btrim(p.data->>'educationLevel'),'') is not null order by value",String.class),"grades",jdbc.queryForList("select distinct btrim(p.data->>'grade') as value from student_profiles p join app_users u on u.id=p.user_id where u.role='STUDENT' and nullif(btrim(p.data->>'grade'),'') is not null order by value",String.class));
    }
    public Detail detail(UUID studentId,String type,LocalDate from,LocalDate to,int page,int size){
        actor.admin();page(page,size);var q=query(new Filter("","","",type,from,to,"ALL"));
        var studentArgs=new ArrayList<>(q.args());studentArgs.add(studentId);
        var students=jdbc.query(q.sql()+"select c.*,count(f.id) as attempts,count(f.id) filter(where f.quiz_type='HOLLAND') as holland_attempts,count(f.id) filter(where f.quiz_type='MI') as mi_attempts,max(f.created_at) as last_attempt from cohort c left join filtered f on f.user_id=c.id where c.id=? group by c.id,c.display_name,c.username,c.active,c.education_level,c.grade",this::student,studentArgs.toArray());
        if(students.isEmpty())throw ApiException.missing();
        long total=jdbc.queryForObject(q.sql()+"select count(*) from filtered where user_id=?",Long.class,studentArgs.toArray());
        studentArgs.add(size);studentArgs.add(page*size);
        var attempts=jdbc.query(q.sql()+"select * from filtered where user_id=? order by created_at desc,id desc limit ? offset ?",(rs,row)->{
            JsonNode normalized=json(rs.getString("normalized_scores"));String kind=rs.getString("quiz_type");
            var top=DIMENSIONS.get(kind).stream().filter(normalized::has).sorted(Comparator.comparingDouble((String code)->normalized.path(code).asDouble()).reversed()).limit(3).toList();
            return new Attempt(rs.getObject("id",UUID.class),rs.getObject("quiz_version_id",UUID.class),kind,rs.getInt("version"),rs.getString("title"),rs.getTimestamp("created_at").toInstant(),json(rs.getString("scores")),normalized,top);
        },studentArgs.toArray());
        return new Detail(students.getFirst(),new Page<>(attempts,total,page,size));
    }
    private JsonNode json(String value){try{return mapper.readTree(value);}catch(Exception ex){throw new IllegalStateException("Invalid stored quiz result",ex);}}
}
