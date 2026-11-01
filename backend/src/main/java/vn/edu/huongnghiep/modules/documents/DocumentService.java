package vn.edu.huongnghiep.modules.documents;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.*;
import vn.edu.huongnghiep.modules.auth.CurrentActor;
import vn.edu.huongnghiep.shared.*;
@Service
public class DocumentService {
 private final JdbcTemplate jdbc;private final CurrentActor actor;private final AuditService audit;
 public DocumentService(JdbcTemplate jdbc,CurrentActor actor,AuditService audit){this.jdbc=jdbc;this.actor=actor;this.audit=audit;}
 public record Meta(UUID id,String name,int size,String url) {}
 public record File(String name,byte[] bytes) {}
 public static void validate(byte[] bytes){
  if(bytes.length==0||bytes.length>10*1024*1024)throw ApiException.invalid("PDF cần từ 1 byte đến 10 MB.");
  if(bytes.length<5||!new String(bytes,0,5,java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-"))throw ApiException.invalid("File không phải PDF hợp lệ.");
  try(var pdf=Loader.loadPDF(bytes)){
   if(pdf.isEncrypted()||pdf.getNumberOfPages()<1||pdf.getNumberOfPages()>2000)throw ApiException.invalid("PDF cần không đặt mật khẩu và có từ 1 đến 2000 trang.");
   var seen=Collections.newSetFromMap(new IdentityHashMap<COSBase,Boolean>());var queue=new ArrayDeque<COSBase>();queue.add(pdf.getDocumentCatalog().getCOSObject());int count=0;
   while(!queue.isEmpty()){
    var obj=queue.removeFirst();if(!seen.add(obj))continue;if(++count>200000)throw ApiException.invalid("PDF quá phức tạp. Hãy xuất lại bản tài liệu đơn giản.");
    if(obj instanceof COSObject o){if(o.getObject()!=null)queue.add(o.getObject());}
    else if(obj instanceof COSDictionary d){
     for(String key:List.of("JS","JavaScript","EmbeddedFiles","XFA","RichMediaContent"))if(d.containsKey(COSName.getPDFName(key)))throw ApiException.invalid("PDF có mã chạy hoặc file đính kèm bên trong. Hãy xuất lại PDF thông thường.");
     String action=d.getNameAsString(COSName.S);if(Set.of("JavaScript","Launch","SubmitForm","ImportData","GoToR","Rendition","Movie","Sound").contains(Objects.toString(action,"")))throw ApiException.invalid("PDF có hành động không được hỗ trợ. Hãy xuất lại PDF thông thường.");
     for(var child:d.getValues())if(child!=null)queue.add(child);
    }else if(obj instanceof COSArray a){for(var child:a)if(child!=null)queue.add(child);}
   }
  }catch(java.io.IOException|IllegalArgumentException e){throw ApiException.invalid("Không đọc được PDF. Kiểm tra file có bị hỏng hoặc đặt mật khẩu không.");}
 }
 @Transactional public Meta upload(MultipartFile file)throws java.io.IOException {
  var user=actor.admin();if(file==null||file.isEmpty()||file.getSize()>10*1024*1024)throw ApiException.invalid("Chọn PDF không rỗng, tối đa 10 MB.");
  String name=Objects.toString(file.getOriginalFilename(),"tai-lieu.pdf").replace('\\','/');name=name.substring(name.lastIndexOf('/')+1).replaceAll("[\\p{Cntrl}]", "").strip();
  if(name.isEmpty()||name.length()>255||!name.toLowerCase(Locale.ROOT).endsWith(".pdf"))throw ApiException.invalid("Tên file cần kết thúc bằng .pdf và tối đa 255 ký tự.");
  byte[] bytes=file.getBytes();validate(bytes);UUID id=UUID.randomUUID();jdbc.update("insert into pdf_documents(id,uploaded_by,name,size,content) values(?,?,?,?,?)",id,user.id,name,bytes.length,bytes);audit.record(user.id,"PDF_UPLOADED",id);return new Meta(id,name,bytes.length,"/api/documents/"+id);
 }
 private Meta meta(java.sql.ResultSet r,int i)throws java.sql.SQLException {UUID id=r.getObject("id",UUID.class);return new Meta(id,r.getString("name"),r.getInt("size"),"/api/documents/"+id);}
 public List<Meta> news(UUID id){return jdbc.query("select d.id,d.name,d.size from news_documents l join pdf_documents d on d.id=l.document_id where l.post_id=? order by l.sort_order",this::meta,id);}
 public Map<UUID,List<Meta>> learning(){var out=new HashMap<UUID,List<Meta>>();jdbc.query("select l.item_id,d.id,d.name,d.size from learning_documents l join pdf_documents d on d.id=l.document_id order by l.sort_order",r->{UUID id=r.getObject("id",UUID.class);out.computeIfAbsent(r.getObject("item_id",UUID.class),k->new ArrayList<>()).add(new Meta(id,r.getString("name"),r.getInt("size"),"/api/documents/"+id));});return out;}
 public void bindNews(UUID id,List<UUID> ids){bind("news_documents","post_id",id,ids);}
 public void bindLearning(UUID id,List<UUID> ids){bind("learning_documents","item_id",id,ids);}
 private void bind(String table,String column,UUID owner,List<UUID> input){
  if(input==null)return;if(input.size()>10||input.stream().anyMatch(Objects::isNull))throw ApiException.invalid("Tối đa 10 tài liệu PDF mỗi mục.");var ids=input.stream().distinct().toList();
  for(UUID id:ids.stream().sorted().toList())if(jdbc.queryForList("select id from pdf_documents where id=? for update",id).isEmpty())throw ApiException.invalid("PDF không còn tồn tại. Hãy tải file lên lại.");
  jdbc.update("delete from "+table+" where "+column+"=?",owner);int order=0;for(UUID id:ids){jdbc.update("insert into "+table+"("+column+",document_id,sort_order) values(?,?,?)",owner,id,order++);jdbc.update("update pdf_documents set ever_attached=true where id=?",id);}
 }
 @Transactional public void removeStaged(UUID id){var user=actor.admin();if(jdbc.update("delete from pdf_documents where id=? and ever_attached=false",id)!=1)throw ApiException.invalid("File đã được lưu với nội dung. Chỉ gỡ khỏi bài viết hoặc khóa học khi chỉnh sửa.");audit.record(user.id,"PDF_UPLOAD_REMOVED",id);}
 private boolean visible(UUID id){
  var user=actor.optional();if(user!=null&&"ADMIN".equals(user.role)){actor.admin();return true;}
  if(Boolean.TRUE.equals(jdbc.queryForObject("select exists(select 1 from news_documents l join news_posts n on n.id=l.post_id where l.document_id=? and n.deleted_at is null and n.status='PUBLISHED' and n.published_at<=now())",Boolean.class,id)))return true;
  for(UUID item:jdbc.queryForList("select item_id from learning_documents where document_id=?",UUID.class,id)){
   Boolean allowed=jdbc.queryForObject("with recursive chain as (select id,parent_id,published,deleted_at,ARRAY[id] as path from learning_resources where id=? union all select p.id,p.parent_id,p.published,p.deleted_at,c.path||p.id from learning_resources p join chain c on p.id=c.parent_id where not p.id=any(c.path) and cardinality(c.path)<8) select coalesce(bool_and(published and deleted_at is null) and bool_or(parent_id is null),false) from chain",Boolean.class,item);if(Boolean.TRUE.equals(allowed))return true;
  }return false;
 }
 @Transactional(readOnly=true) public File file(UUID id){if(!visible(id))throw ApiException.missing();var rows=jdbc.query("select name,content from pdf_documents where id=?",(r,i)->new File(r.getString("name"),r.getBytes("content")),id);if(rows.isEmpty())throw ApiException.missing();return rows.getFirst();}
}
