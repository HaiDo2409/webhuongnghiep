package vn.edu.huongnghiep.modules.news;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.URI;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.huongnghiep.modules.auth.CurrentActor;
import vn.edu.huongnghiep.shared.*;

@Service
@Transactional(readOnly=true)
public class NewsService {
    private final vn.edu.huongnghiep.modules.documents.DocumentService documents;
    private final JdbcTemplate jdbc; private final ObjectMapper mapper; private final CurrentActor actor; private final AuditService audit;
    private static final String VISIBLE="n.deleted_at is null and n.status='PUBLISHED' and n.published_at<=now()";
    public NewsService(JdbcTemplate jdbc,ObjectMapper mapper,CurrentActor actor,AuditService audit,vn.edu.huongnghiep.modules.documents.DocumentService documents){this.documents=documents;this.jdbc=jdbc;this.mapper=mapper;this.actor=actor;this.audit=audit;}
    public record Input(Long revision,String title,String summary,String body,String category,String kind,String status,boolean original,String sourceName,String sourceUrl,String imageUrl,String videoUrl,String videoMode,boolean featured,Integer admissionYear,Instant publishedAt,Instant deadline,List<UUID> schoolIds,List<UUID> programIds,List<UUID> tagIds,List<UUID> documentIds){}
    public record Page(List<ObjectNode> items,long total,int page,int size){}

    private ObjectNode row(ResultSet rs,int index)throws SQLException {
        var n=mapper.createObjectNode();
        for(String field:List.of("id","title","summary","body","category","kind","status"))n.put(field,rs.getString(field));
        n.put("sourceName",rs.getString("source_name"));n.put("sourceUrl",rs.getString("source_url"));n.put("imageUrl",rs.getString("image_url"));
        n.put("videoUrl",rs.getString("video_url"));n.put("videoMode",rs.getString("video_mode"));
        n.put("original",rs.getBoolean("original"));n.put("featured",rs.getBoolean("featured"));n.put("revision",rs.getLong("revision"));
        if(rs.getObject("admission_year")!=null)n.put("admissionYear",rs.getInt("admission_year"));
        for(String field:List.of("published_at","deadline","updated_at")){var time=rs.getTimestamp(field);if(time!=null)n.put(switch(field){case "published_at"->"publishedAt";case "updated_at"->"updatedAt";default->field;},time.toInstant().toString());}
        return n;
    }
    public Page list(boolean admin,String q,String category,String kind,UUID school,Integer year,String status,UUID tag,UUID program,String career,int page,int size){
        if(admin)actor.admin();if(page<0||page>10000||size<1||size>30)throw ApiException.invalid("Phân trang không hợp lệ (1–30 bài/trang).");
        if(q!=null&&q.length()>200)throw ApiException.invalid("Từ khóa tối đa 200 ký tự.");
        StringBuilder where=new StringBuilder(admin?"n.deleted_at is null":VISIBLE);List<Object> args=new ArrayList<>();
        if(q!=null&&!q.isBlank()){where.append(" and (n.title ilike ? or n.summary ilike ?)");args.add("%"+q.strip()+"%");args.add("%"+q.strip()+"%");}
        for(var filter:List.of(new String[]{"category",category},new String[]{"kind",kind},new String[]{"status",admin?status:null}))if(filter[1]!=null&&!filter[1].isBlank()){where.append(" and n."+filter[0]+"=?");args.add(filter[1]);}
        if(year!=null){where.append(" and n.admission_year=?");args.add(year);}
        if(school!=null){where.append(" and exists(select 1 from news_schools l join schools s on s.id=l.school_id where l.post_id=n.id and l.school_id=?");if(!admin)where.append(" and s.active");where.append(")");args.add(school);}
        if(program!=null){where.append(" and exists(select 1 from news_programs l join programs p on p.id=l.program_id join schools s on s.id=p.school_id where l.post_id=n.id and p.id=? and p.published and s.active)");args.add(program);}
        if(tag!=null){where.append(" and exists(select 1 from news_tags l join catalog_tags t on t.id=l.tag_id and t.active where l.post_id=n.id and t.id=?)");args.add(tag);}
        if(career!=null&&!career.isBlank()){where.append(" and exists(select 1 from news_tags nt join career_tags ct on ct.tag_id=nt.tag_id join catalog_tags t on t.id=nt.tag_id and t.active where nt.post_id=n.id and ct.career_id=?)");args.add(career);}
        long total=jdbc.queryForObject("select count(*) from news_posts n where "+where,Long.class,args.toArray());
        args.add(size);args.add(page*size);
        var rows=jdbc.query("select n.* from news_posts n where "+where+" order by n.published_at desc nulls last,n.updated_at desc,n.id limit ? offset ?",this::row,args.toArray());
        rows.forEach(n->n.remove("body"));return new Page(rows,total,page,size);
    }
    public ObjectNode detail(UUID id,boolean admin){
        if(admin)actor.admin();var rows=jdbc.query("select n.* from news_posts n where n.id=? and "+(admin?"n.deleted_at is null":VISIBLE),this::row,id);
        if(rows.isEmpty())throw ApiException.missing();var node=rows.getFirst();node.set("documents",mapper.valueToTree(documents.news(id)));
        node.set("schools",mapper.valueToTree(jdbc.queryForList("select s.id,s.code,s.name from news_schools l join schools s on s.id=l.school_id where l.post_id=?"+(admin?"":" and s.active")+" order by s.name",id)));
        node.set("programs",mapper.valueToTree(jdbc.queryForList("select p.id,p.major,p.admission_year as year,s.code as school_code from news_programs l join programs p on p.id=l.program_id join schools s on s.id=p.school_id where l.post_id=?"+(admin?"":" and p.published and s.active")+" order by s.code,p.major",id)));
        node.set("tags",mapper.valueToTree(jdbc.queryForList("select t.id,t.code,t.name from news_tags l join catalog_tags t on t.id=l.tag_id where l.post_id=?"+(admin?"":" and t.active")+" order by t.name",id)));
        return node;
    }
    public Object options(boolean admin){
        if(admin)actor.admin();Map<String,Object> result=new HashMap<>();
        result.put("schools",jdbc.queryForList("select id,code,name from schools where active order by code"));
        result.put("tags",jdbc.queryForList("select id,code,name from catalog_tags where active order by name"));
        result.put("years",jdbc.queryForList("select distinct admission_year as year from news_posts n where "+VISIBLE+" and admission_year is not null order by year desc"));
        if(admin)result.put("programs",jdbc.queryForList("select p.id,p.major,p.admission_year as year,s.id as school_id,s.code as school_code from programs p join schools s on s.id=p.school_id where p.published and s.active order by s.code,p.major,p.admission_year desc"));
        return result;
    }
    public Object highlights(){
        var result=Map.of("featured",jdbc.query("select n.* from news_posts n where "+VISIBLE+" and n.featured order by n.published_at desc,n.id limit 1",this::row),
            "deadlines",jdbc.query("select n.* from news_posts n where "+VISIBLE+" and n.deadline>=now() order by n.deadline,n.id limit 5",this::row),
            "videos",jdbc.query("select n.* from news_posts n where "+VISIBLE+" and n.kind='VIDEO' order by n.published_at desc,n.id limit 3",this::row));
        result.values().forEach(rows->rows.forEach(n->n.remove("body")));return result;
    }
    private String text(String s,int max,String name,boolean required){String v=s==null?"":s.strip();if(v.length()>max||(required&&v.isBlank()))throw ApiException.invalid(name+" "+(required?"không được trống; ":"")+"tối đa "+max+" ký tự.");return v;}
    private String url(String s,String label){String v=text(s,2000,label,false);if(v.isBlank())return v;try{URI u=URI.create(v);if(!Set.of("https","http").contains(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null)throw new IllegalArgumentException();}catch(IllegalArgumentException ex){throw ApiException.invalid(label+" cần URL HTTP/HTTPS đầy đủ.");}return v;}
    private List<UUID> ids(List<UUID> ids){if(ids==null)return List.of();if(ids.size()>100||ids.stream().anyMatch(Objects::isNull))throw ApiException.invalid("Tối đa 100 liên kết cho mỗi loại.");return ids.stream().distinct().toList();}
    private void checkLinks(String table,List<UUID> ids){for(UUID id:ids)if(!Boolean.TRUE.equals(jdbc.queryForObject("select exists(select 1 from "+table+" where id=?)",Boolean.class,id)))throw ApiException.invalid("Liên kết không tồn tại. Hãy tải lại danh mục.");}
    @Transactional
    public ObjectNode save(UUID id,Input in){
        var admin=actor.admin();if(in==null)throw ApiException.invalid("Thiếu dữ liệu bài viết.");
        String title=text(in.title(),240,"Tiêu đề",true),summary=text(in.summary(),1000,"Tóm tắt",true),body=text(in.body(),50000,"Nội dung",false);
        if(!Set.of("ADMISSIONS","SCHOLARSHIP","CAREER","EXPERIENCE","EVENT").contains(Objects.toString(in.category(),""))||!Set.of("ARTICLE","VIDEO","DOCUMENT").contains(Objects.toString(in.kind(),""))||!Set.of("DRAFT","PUBLISHED","ARCHIVED").contains(Objects.toString(in.status(),"")))throw ApiException.invalid("Chuyên mục, loại bài hoặc trạng thái không hợp lệ.");
        String source=url(in.sourceUrl(),"Đường dẫn nguồn"),image=url(in.imageUrl(),"Ảnh đại diện"),name=text(in.sourceName(),200,"Tên nguồn/tác giả",false);
        String videoMode=in.videoMode()==null?"EMBED":in.videoMode();
        if(!Set.of("EMBED","LINK").contains(videoMode))throw ApiException.invalid("Chọn nhúng video hoặc đường dẫn tới video.");
        String video=url(in.videoUrl(),"Đường dẫn video");
        if(!video.isBlank()) {
            if("EMBED".equals(videoMode)) {
                String videoId=YouTubeVideo.id(video);
                if(videoId==null)throw ApiException.invalid("Link nhúng YouTube không hợp lệ. Dán link Chia sẻ của video hoặc chọn Đường dẫn tới video.");
                video="https://www.youtube.com/watch?v="+videoId;
            }
            if("VIDEO".equals(in.kind()) && source.isBlank())source=video;
        }
        if(in.admissionYear()!=null&&(in.admissionYear()<2000||in.admissionYear()>2100))throw ApiException.invalid("Năm cần trong khoảng 2000–2100.");
        if("PUBLISHED".equals(in.status())&&(name.isBlank()||(!in.original()&&source.isBlank()&&!"DOCUMENT".equals(in.kind()))||("VIDEO".equals(in.kind())&&source.isBlank())||(in.original()&&"ARTICLE".equals(in.kind())&&body.isBlank())))throw ApiException.invalid("Xuất bản cần tên nguồn/tác giả, bài tổng hợp/video cần link gốc; bài tự viết cần nội dung.");
        if("DOCUMENT".equals(in.kind())&&"PUBLISHED".equals(in.status())&&(in.documentIds()==null?(id==null||documents.news(id).isEmpty()):in.documentIds().isEmpty()))throw ApiException.invalid("Bản tin tài liệu cần ít nhất một file PDF trước khi công khai.");
        var schools=ids(in.schoolIds());var programs=ids(in.programIds());var tags=ids(in.tagIds());checkLinks("schools",schools);checkLinks("programs",programs);checkLinks("catalog_tags",tags);
        boolean create=id==null;if(create)id=UUID.randomUUID();else{
            var rows=jdbc.queryForList("select revision from news_posts where id=? and deleted_at is null for update",id);if(rows.isEmpty())throw ApiException.missing();
            if(in.revision()==null||in.revision().longValue()!=((Number)rows.getFirst().get("revision")).longValue())throw new ApiException(HttpStatus.CONFLICT,"Bài đã được sửa ở nơi khác. Hãy mở lại trước khi lưu.");
        }
        Instant published=in.publishedAt();if("PUBLISHED".equals(in.status())&&published==null)published=Instant.now();
        if(create)jdbc.update("insert into news_posts(id,title,summary,category,kind,status) values(?,?,?,?,?,?)",id,title,summary,in.category(),in.kind(),in.status());
        jdbc.update("update news_posts set title=?,summary=?,body=?,category=?,kind=?,status=?,original=?,source_name=?,source_url=?,image_url=?,video_url=?,video_mode=?,featured=?,admission_year=?,published_at=?,deadline=?,revision=revision+1,updated_at=now() where id=?",title,summary,body,in.category(),in.kind(),in.status(),in.original(),name,source,image,video,videoMode,in.featured(),in.admissionYear(),published==null?null:Timestamp.from(published),in.deadline()==null?null:Timestamp.from(in.deadline()),id);
        replaceLinks("news_schools","school_id",id,schools);replaceLinks("news_programs","program_id",id,programs);replaceLinks("news_tags","tag_id",id,tags);
        documents.bindNews(id,in.documentIds());
        audit.record(admin.id,create?"NEWS_CREATED":"NEWS_UPDATED",id);return detail(id,true);
    }
    private void replaceLinks(String table,String column,UUID id,List<UUID> targets){jdbc.update("delete from "+table+" where post_id=?",id);for(var target:targets)jdbc.update("insert into "+table+"(post_id,"+column+") values(?,?)",id,target);}
    @Transactional public void delete(UUID id,long revision){var user=actor.admin();if(jdbc.update("update news_posts set deleted_at=now(),revision=revision+1,updated_at=now() where id=? and revision=? and deleted_at is null",id,revision)!=1)throw new ApiException(HttpStatus.CONFLICT,"Bài đã thay đổi hoặc đã bị xóa. Hãy tải lại danh sách.");audit.record(user.id,"NEWS_DELETED",id);}
}
