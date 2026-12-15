package vn.edu.huongnghiep.modules.learning;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.URI;
import java.sql.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import vn.edu.huongnghiep.modules.auth.CurrentActor;
import vn.edu.huongnghiep.shared.*;
@RestController
public class LearningController {
 private final vn.edu.huongnghiep.modules.documents.DocumentService documents;
 private final JdbcTemplate jdbc;private final ObjectMapper mapper;private final CurrentActor actor;private final AuditService audit;
 public LearningController(JdbcTemplate jdbc,ObjectMapper mapper,CurrentActor actor,AuditService audit,vn.edu.huongnghiep.modules.documents.DocumentService documents){this.documents=documents;this.jdbc=jdbc;this.mapper=mapper;this.actor=actor;this.audit=audit;}
 public record Resource(String title,String url,String platform,boolean free) {}
 public record Input(Long revision,String kind,UUID parentId,String name,String description,String category,String url,List<Resource> resources,int sortOrder,boolean published,List<UUID> documentIds) {}
 private ObjectNode row(ResultSet r,int index)throws SQLException {
  var n=mapper.createObjectNode();for(String f:List.of("id","slug","kind","name","description","category","url"))n.put(f,r.getString(f));
  n.put("parentId",r.getString("parent_id"));n.put("sortOrder",r.getInt("sort_order"));n.put("published",r.getBoolean("published"));n.put("revision",r.getLong("revision"));n.put("deleted",r.getTimestamp("deleted_at")!=null);
  try{n.set("resources",mapper.readTree(r.getString("resources")));}catch(Exception e){throw new SQLException(e);}return n;
 }
 private List<ObjectNode> rows(){var result=jdbc.query("select * from learning_resources order by sort_order,name,id",this::row);var files=documents.learning();for(var n:result)n.set("documents",mapper.valueToTree(files.getOrDefault(UUID.fromString(n.path("id").asText()),List.of())));return result;}
 @GetMapping("/api/admin/learning-resources") public Object admin(){actor.admin();return rows();}
 @GetMapping("/api/learning-resources") public Object visible(){var all=rows().stream().filter(n->n.path("published").asBoolean()&&!n.path("deleted").asBoolean()).toList();return Map.of("skills",tree(all,null,0),"portals",all.stream().filter(n->n.path("kind").asText().equals("PORTAL")).map(this::publicNode).toList());}
 private ObjectNode publicNode(ObjectNode n){var p=mapper.createObjectNode();p.put("id",n.path("slug").asText("").isBlank()?n.path("id").asText():n.path("slug").asText());for(String f:List.of("name","description","category","url"))p.set(f,n.get(f));p.set("resources",n.get("resources"));p.set("documents",n.get("documents"));return p;}
 private List<ObjectNode> tree(List<ObjectNode> all,String parent,int depth){var result=new ArrayList<ObjectNode>();if(depth>8)return result;for(var n:all)if(!n.path("kind").asText().equals("PORTAL")&&Objects.equals(n.path("parentId").isNull()?null:n.path("parentId").asText(),parent)){var p=publicNode(n);p.put("level",depth==0?"field":depth==1?"track":"skill");p.set("children",mapper.valueToTree(tree(all,n.path("id").asText(),depth+1)));result.add(p);}return result;}
 private String text(String value,int max,String label,boolean required){String v=value==null?"":value.strip();if(v.length()>max||required&&v.isBlank())throw ApiException.invalid(label+" "+(required?"không được trống; ":"")+"tối đa "+max+" ký tự.");return v;}
 private String url(String value,boolean required){String v=text(value,2000,"Đường dẫn",required);if(v.isEmpty())return v;try{var u=URI.create(v);if(!("http".equalsIgnoreCase(u.getScheme())||"https".equalsIgnoreCase(u.getScheme()))||u.getHost()==null||u.getUserInfo()!=null)throw new IllegalArgumentException();}catch(IllegalArgumentException e){throw ApiException.invalid("Đường dẫn cần là URL HTTP/HTTPS đầy đủ.");}return v;}
 private void lock(){jdbc.queryForList("select pg_advisory_xact_lock(72601320)");}
 private ObjectNode find(UUID id,List<ObjectNode> all){return all.stream().filter(n->n.path("id").asText().equals(id.toString())).findFirst().orElseThrow(ApiException::missing);}
 private void revision(ObjectNode n,Long revision){if(revision==null||revision!=n.path("revision").asLong())throw new ApiException(HttpStatus.CONFLICT,"Mục này vừa được sửa. Hãy mở lại trước khi lưu.");}
 private void hierarchy(UUID id,UUID parent,List<ObjectNode> all){if(parent!=null){var p=find(parent,all);if(p.path("deleted").asBoolean()||p.path("kind").asText().equals("PORTAL"))throw ApiException.invalid("Chọn nhóm hoặc khóa học đang có.");}Map<String,String> parents=new HashMap<>();for(var n:all)if(!n.path("deleted").asBoolean()&&!n.path("kind").asText().equals("PORTAL"))parents.put(n.path("id").asText(),n.path("parentId").isNull()?null:n.path("parentId").asText());parents.put(id.toString(),parent==null?null:parent.toString());for(String start:parents.keySet()){Set<String> seen=new HashSet<>();String current=start;while(current!=null){if(!seen.add(current)||seen.size()>8)throw ApiException.invalid("Không thể tạo vòng lặp hoặc lộ trình sâu quá 8 cấp.");current=parents.get(current);}}}
 @Transactional @PostMapping("/api/admin/learning-resources") public Object create(@RequestBody Input in){return save(null,in);}
 @Transactional @PutMapping("/api/admin/learning-resources/{id}") public Object edit(@PathVariable UUID id,@RequestBody Input in){return save(id,in);}
 private Object save(UUID id,Input in){var user=actor.admin();if(in==null)throw ApiException.invalid("Thiếu nội dung.");lock();var all=rows();boolean fresh=id==null;if(fresh)id=UUID.randomUUID();else{var old=find(id,all);if(old.path("deleted").asBoolean())throw ApiException.missing();revision(old,in.revision());if(!old.path("kind").asText().equals(in.kind()))throw ApiException.invalid("Loại mục không thể đổi; hãy tạo mục mới.");}
  if(!Set.of("GROUP","COURSE","PORTAL").contains(Objects.toString(in.kind(),"")))throw ApiException.invalid("Loại nội dung không hợp lệ.");
  String name=text(in.name(),200,"Tên",true),description=text(in.description(),20000,"Mô tả",false),category=text(in.category(),100,"Chuyên mục",in.kind().equals("PORTAL")),link=url(in.url(),in.kind().equals("PORTAL"));
  if(in.sortOrder()<0||in.sortOrder()>100000)throw ApiException.invalid("Thứ tự cần trong khoảng 0–100000.");if(in.kind().equals("PORTAL")&&in.parentId()!=null||in.kind().equals("COURSE")&&in.parentId()==null)throw ApiException.invalid("Khóa học cần nhóm cha; cổng thông tin không có nhóm cha.");hierarchy(id,in.parentId(),all);
  var links=in.resources()==null?List.<Resource>of():in.resources();if(links.size()>50)throw ApiException.invalid("Tối đa 50 link bài học mỗi mục.");var resources=new ArrayList<Resource>();for(var r:links){if(r==null)throw ApiException.invalid("Bài học không hợp lệ.");resources.add(new Resource(text(r.title(),200,"Tên bài học",true),url(r.url(),true),text(r.platform(),80,"Nền tảng",false),r.free()));}if(in.kind().equals("PORTAL")&&!resources.isEmpty())throw ApiException.invalid("Cổng thông tin chỉ cần link truy cập.");
  String json;try{json=mapper.writeValueAsString(resources);}catch(Exception e){throw ApiException.invalid("Không đọc được bài học.");}if(fresh)jdbc.update("insert into learning_resources(id,kind,name) values(?,?,?)",id,in.kind(),name);
  jdbc.update("update learning_resources set parent_id=?,name=?,description=?,category=?,url=?,resources=?::jsonb,sort_order=?,published=?,revision=revision+1 where id=?",in.parentId(),name,description,category,link,json,in.sortOrder(),in.published(),id);documents.bindLearning(id,in.documentIds());audit.record(user.id,fresh?"LEARNING_CREATED":"LEARNING_UPDATED",id);return find(id,rows());
 }
 @Transactional @DeleteMapping("/api/admin/learning-resources/{id}") public Object delete(@PathVariable UUID id,@RequestParam long revision){var user=actor.admin();lock();var n=find(id,rows());revision(n,revision);if(n.path("deleted").asBoolean())throw ApiException.missing();jdbc.update("update learning_resources set deleted_at=now(),revision=revision+1 where id=?",id);audit.record(user.id,"LEARNING_DELETED",id);return Map.of("saved",true);}
 @Transactional @PostMapping("/api/admin/learning-resources/{id}/restore") public Object restore(@PathVariable UUID id,@RequestParam long revision){var user=actor.admin();lock();var all=rows();var n=find(id,all);revision(n,revision);if(!n.path("deleted").asBoolean())throw ApiException.invalid("Mục này chưa bị xóa.");hierarchy(id,n.path("parentId").isNull()?null:UUID.fromString(n.path("parentId").asText()),all);jdbc.update("update learning_resources set deleted_at=null,revision=revision+1 where id=?",id);audit.record(user.id,"LEARNING_RESTORED",id);return find(id,rows());}
}
