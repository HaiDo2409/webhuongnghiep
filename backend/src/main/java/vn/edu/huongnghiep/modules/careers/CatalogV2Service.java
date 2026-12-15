package vn.edu.huongnghiep.modules.careers;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import java.io.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.huongnghiep.infrastructure.persistence.*;
import vn.edu.huongnghiep.modules.auth.CurrentActor;
import vn.edu.huongnghiep.shared.*;

@Service
public class CatalogV2Service {
    private final JdbcTemplate jdbc;private final ObjectMapper mapper;private final CurrentActor actor;
    private final CareerImportJobRepository jobs;private final AuditService audit;
    private static final Map<String,List<String>> KEYS=new LinkedHashMap<>();
    static {KEYS.put("schools",List.of("id"));KEYS.put("majors",List.of("id"));KEYS.put("careers",List.of("id"));KEYS.put("programs",List.of("id"));KEYS.put("catalog_tags",List.of("id"));KEYS.put("career_tags",List.of("career_id","tag_id"));KEYS.put("program_tags",List.of("program_id","tag_id"));KEYS.put("career_program_decisions",List.of("career_id","program_id"));KEYS.put("tag_assignment_versions",List.of("entity_type","entity_id"));}
    public CatalogV2Service(JdbcTemplate jdbc,ObjectMapper mapper,CurrentActor actor,CareerImportJobRepository jobs,AuditService audit){this.jdbc=jdbc;this.mapper=mapper;this.actor=actor;this.jobs=jobs;this.audit=audit;}
    public record Issue(String sheet,int row,String column,String message){}
    public record Display(String sheet,int row,String key,String action,Map<String,String> before,Map<String,String> after){}
    public record Preview(UUID id,String filename,List<Issue> errors,List<Display> rows,Map<String,Map<String,Integer>> counts){}
    private JsonNode json(String s){try{return mapper.readTree(s);}catch(Exception e){throw ApiException.invalid("JSON không hợp lệ.");}}
    private ObjectNode object(String s){var n=json(s);if(!(n instanceof ObjectNode o))throw ApiException.invalid("Cần đối tượng JSON.");return o;}
    private ArrayNode array(String s){var n=json(s);if(!(n instanceof ArrayNode a))throw ApiException.invalid("Cần danh sách JSON.");return a;}
    private List<ObjectNode> load(String table){if(!KEYS.containsKey(table))throw new IllegalArgumentException();return jdbc.queryForList("select to_jsonb(t)::text from "+table+" t order by "+String.join(",",KEYS.get(table)),String.class).stream().map(this::object).toList();}
    private String key(String table,JsonNode n){return String.join("|",KEYS.get(table).stream().map(k->n.path(k).asText()).toList());}
    private static boolean same(JsonNode a,JsonNode b){if(a==null||b==null)return a==b;if(a.isNumber()&&b.isNumber())return a.decimalValue().compareTo(b.decimalValue())==0;if(a.isObject()&&b.isObject()){if(a.size()!=b.size())return false;var names=a.fieldNames();while(names.hasNext()){String k=names.next();if(!same(a.get(k),b.get(k)))return false;}return true;}if(a.isArray()&&b.isArray()){if(a.size()!=b.size())return false;for(int i=0;i<a.size();i++)if(!same(a.get(i),b.get(i)))return false;return true;}return a.equals(b);}
    private final class Plan {
        final Map<String,LinkedHashMap<String,ObjectNode>> original=new LinkedHashMap<>(),state=new LinkedHashMap<>();
        final List<Issue> errors=new ArrayList<>();final List<Display> displays=new ArrayList<>();final Set<String> seen=new HashSet<>();
        final Map<String,String> schoolIds=new HashMap<>(),majorIds=new HashMap<>(),careerIds=new HashMap<>(),programIds=new HashMap<>(),tagIds=new HashMap<>();
        final Set<String> touchedAssignments=new HashSet<>();
        Plan(){for(String t:KEYS.keySet()){var a=new LinkedHashMap<String,ObjectNode>();var b=new LinkedHashMap<String,ObjectNode>();for(var n:load(t)){a.put(key(t,n),n);b.put(key(t,n),n.deepCopy());}original.put(t,a);state.put(t,b);}refresh();}
        void refresh(){for(var n:state.get("schools").values())schoolIds.put(n.path("code").asText(),n.path("id").asText());for(var n:state.get("majors").values()){majorIds.put(n.path("id").asText(),n.path("id").asText());if(n.hasNonNull("external_key"))majorIds.put(n.path("external_key").asText(),n.path("id").asText());}for(var n:state.get("careers").values()){careerIds.put(n.path("id").asText(),n.path("id").asText());if(n.hasNonNull("onet_code"))careerIds.put(n.path("onet_code").asText(),n.path("id").asText());}for(var n:state.get("programs").values())programIds.put(n.path("id").asText(),n.path("id").asText());for(var n:state.get("catalog_tags").values())tagIds.put(n.path("code").asText(),n.path("id").asText());}
        ObjectNode get(String table,String id){return state.get(table).get(id);}
        void put(String table,ObjectNode n){state.get(table).put(key(table,n),n);}
        ObjectNode create(String table,String id){var n=mapper.createObjectNode().put("id",id);switch(table){case "schools" -> {n.put("active",true).put("revision",0).put("created_at",Instant.now().toString()).put("admission_plan_verified",false);n.putNull("website");n.putNull("admission_plan_url");n.putNull("admission_plan_year");}case "majors" -> {n.put("verified",false);for(String k:List.of("external_key","official_code","source_url","data_year"))n.putNull(k);}case "catalog_tags" -> n.put("active",true).put("origin","ADMIN").put("revision",0);case "careers" -> {n.put("published",false).put("revision",0);n.putObject("data");}case "programs" -> {n.put("published",false).put("verified",false).put("revision",0);n.set("subject_groups",mapper.createArrayNode());n.set("holland_profile",mapper.createObjectNode());n.set("admission_details",mapper.createObjectNode());n.set("benchmark_history",mapper.createArrayNode());for(String k:List.of("major_id","benchmark","benchmark_year","source_url"))n.putNull(k);}default -> throw new IllegalArgumentException();}put(table,n);return n;}
        void revision(CatalogV2Workbook.TableRow row,ObjectNode n){String v=row.get("revision");if(!v.isBlank()&&(!v.matches("\\d+")||!v.equals(n.path("revision").asText())))throw ApiException.invalid("Dữ liệu đã thay đổi so với file xuất. Hãy xuất lại trước khi sửa.");}
        String ref(Map<String,String> ids,String v,String label){String id=ids.get(v);if(id==null)throw ApiException.invalid(label+" không tồn tại trong file hoặc danh mục: "+v);return id;}
        void display(String sheet,CatalogV2Workbook.TableRow row,String id,Map<String,String> before,Map<String,String> after,boolean exists){String action=!exists?"ADD":before.equals(after)?"UNCHANGED":"UPDATE";displays.add(new Display(sheet,row.row(),id,action,before,after));}
        ArrayNode changes(){var result=mapper.createArrayNode();for(String t:KEYS.keySet()){var all=new LinkedHashSet<>(original.get(t).keySet());all.addAll(state.get(t).keySet());for(String k:all){var before=original.get(t).get(k);var after=state.get(t).get(k);if(same(before,after))continue;var c=result.addObject().put("table",t).put("key",k);c.set("before",before==null?NullNode.instance:before);c.set("after",after==null?NullNode.instance:after);}}return result;}
    }
    private String id(String prefix,String key){try{return UUID.fromString(key).toString();}catch(Exception e){return UUID.nameUUIDFromBytes((prefix+":"+key).getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();}}
    private static String required(String v,String label,int max){if(v.isBlank()||v.equals("#XOA")||v.length()>max)throw ApiException.invalid(label+" bắt buộc, tối đa "+max+" ký tự.");return v;}
    private static boolean bool(String v){if(!Set.of("TRUE","FALSE").contains(v.toUpperCase(Locale.ROOT)))throw ApiException.invalid("Dùng TRUE hoặc FALSE.");return v.equalsIgnoreCase("TRUE");}
    private static int year(String v){try{int y=Integer.parseInt(v);if(y<2000||y>2100)throw new Exception();return y;}catch(Exception e){throw ApiException.invalid("Năm phải là số nguyên 2000–2100.");}}
    private static String code(String v,int max){if(!v.matches("[A-Z0-9][A-Z0-9_-]{1,"+(max-1)+"}"))throw ApiException.invalid("Mã cần 2–"+max+" chữ hoa, số, _ hoặc -.");return v;}
    private void text(ObjectNode n,String field,String v,int max,boolean url){if(v.isBlank())return;if(v.equals("#XOA")){n.putNull(field);return;}if(v.length()>max||url&&!CareerWorkbookReader.validUrl(v))throw ApiException.invalid("Sai định dạng hoặc độ dài trường "+field);n.put(field,v);}
    private void flag(ObjectNode n,String field,String v){if(!v.isBlank())n.put(field,bool(v));}
    private void yr(ObjectNode n,String field,String v){if(v.equals("#XOA"))n.putNull(field);else if(!v.isBlank())n.put(field,year(v));}
    private void jsonField(ObjectNode n,String field,String v,boolean list){if(v.isBlank())return;if(v.equals("#XOA")){n.set(field,list?mapper.createArrayNode():mapper.createObjectNode());return;}n.set(field,list?array(v):object(v));}
    private String str(JsonNode n,String path){var v=n.get(path);return v==null||v.isNull()?"":v.isContainerNode()?v.toString():v.asText();}
    private String join(JsonNode n){if(!n.isArray())return "";var a=new ArrayList<String>();for(var v:n)a.add(v.isObject()?v.path("name").asText():v.asText());return String.join(";",a);}
    private void list(ObjectNode data,String field,String v,boolean groups){if(v.isBlank()||join(data.path(field)).equals(v))return;var a=mapper.createArrayNode();if(!v.equals("#XOA"))for(String x:v.split(";")){x=x.strip();if(x.isBlank())continue;if(x.length()>255)throw ApiException.invalid("Mỗi tên tối đa 255 ký tự.");if(groups)a.addObject().put("id",CareerImportService.groupId(x)).put("name",x);else a.add(x);}if(a.size()>100)throw ApiException.invalid("Tối đa 100 mục trong một ô.");data.set(field,a);}

    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public Preview preview(byte[] bytes,String filename){var user=actor.admin();var tables=CatalogV2Workbook.read(bytes);var p=new Plan();
        for(String sheet:CatalogV2Workbook.HEADERS.keySet())for(var row:tables.getOrDefault(sheet,List.of()))try{process(p,sheet,row);p.refresh();}catch(ApiException e){p.errors.add(new Issue(sheet,row.row(),row.column(),e.getMessage()));}catch(Exception e){p.errors.add(new Issue(sheet,row.row(),row.column(),"Sai định dạng dữ liệu hoặc tham chiếu."));}
        validateUnique(p,"schools","code");validateUnique(p,"majors","normalized_name");validateUnique(p,"catalog_tags","code");validateUnique(p,"catalog_tags","normalized_name");
        // Keep denormalized names coherent even for programs absent from the workbook.
        for(var program:p.state.get("programs").values()){var school=p.get("schools",program.path("school_id").asText());var originalSchool=p.original.get("schools").get(program.path("school_id").asText());if(school!=null&&(originalSchool==null||!school.path("name").equals(originalSchool.path("name")))){program.put("school",school.path("name").asText());program.put("short_name",school.path("code").asText());}var major=p.get("majors",program.path("major_id").asText());var old=p.original.get("majors").get(program.path("major_id").asText());if(major!=null&&old!=null&&program.path("major").equals(old.path("name"))&&!major.path("name").equals(old.path("name")))program.put("major",major.path("name").asText());}
        for(String target:p.touchedAssignments){String[] a=target.split("\\|",2);var n=p.get("tag_assignment_versions",target);if(n==null)n=mapper.createObjectNode().put("entity_type",a[0]).put("entity_id",a[1]).put("revision",0);else n=n.deepCopy();n.put("revision",n.path("revision").asLong()+1);p.put("tag_assignment_versions",n);}
        // Include cascading name changes in the review instead of silently changing absent rows.
        for(var n:p.state.get("programs").values()){
            var old=p.original.get("programs").get(n.path("id").asText());
            if(old==null||same(old,n))continue;
            int found=-1;for(int i=0;i<p.displays.size();i++)if(p.displays.get(i).sheet().equals("CHUONG_TRINH")&&id("program",p.displays.get(i).key()).equals(n.path("id").asText())){found=i;break;}
            var display=new Display("CHUONG_TRINH",found<0?0:p.displays.get(found).row(),n.path("id").asText(),"UPDATE",programValues(old,p),programValues(n,p));
            if(found<0)p.displays.add(display);else p.displays.set(found,display);
        }
        var changes=p.changes();UUID jobId=null;
        if(p.errors.isEmpty()){var job=new CareerImportJobEntity();job.id=UUID.randomUUID();job.actorId=user.id;job.filename=filename.substring(0,Math.min(255,filename.length()));job.checksum=CareerImportService.hash(bytes);job.status="PREVIEW";job.rows=mapper.createArrayNode();job.changes=mapper.createArrayNode();var supplements=mapper.createObjectNode().put("version",CatalogV2Workbook.VERSION);supplements.set("plan",changes);supplements.set("references",references(changes));supplements.set("plannedDependencies",dependencies(identities(changes)));job.supplements=supplements;job.createdAt=Instant.now();jobs.save(job);jobId=job.id;}
        Map<String,Map<String,Integer>> counts=new LinkedHashMap<>();for(var d:p.displays)counts.computeIfAbsent(d.sheet(),x->new LinkedHashMap<>()).merge(d.action(),1,Integer::sum);
        return new Preview(jobId,filename,p.errors,p.displays,counts);
    }
    private void validateUnique(Plan p,String table,String column){Set<String> seen=new HashSet<>();for(var n:p.state.get(table).values())if(n.hasNonNull(column)&&!seen.add(n.path(column).asText()))p.errors.add(new Issue(table,0,column,"Mã hoặc tên đã tồn tại: "+n.path(column).asText()));}
    private void process(Plan p,String sheet,CatalogV2Workbook.TableRow r){
        String input=required(r.get(CatalogV2Workbook.HEADERS.get(sheet).getFirst()),"Mã",100);
        if(sheet.equals("DIEM_CHUAN")){score(p,r);return;}
        if(sheet.equals("TAG_NGHE")||sheet.equals("TAG_CHUONG_TRINH")||sheet.equals("LOAI_TRU_GOI_Y")){relation(p,sheet,r);return;}
        if(!p.seen.add(sheet+":"+input))throw ApiException.invalid("Mã bị trùng trong sheet.");
        String table=switch(sheet){case "TRUONG"->"schools";case "NGANH_DAO_TAO"->"majors";case "NGHE_NGHIEP"->"careers";case "CHUONG_TRINH"->"programs";case "TAG"->"catalog_tags";default->throw ApiException.invalid("Sheet không hợp lệ.");};
        String target=switch(sheet){case "TRUONG"->p.schoolIds.getOrDefault(input,id("school",input));case "NGANH_DAO_TAO"->p.majorIds.getOrDefault(input,id("major",input));case "NGHE_NGHIEP"->p.careerIds.getOrDefault(input,"onet-"+input);case "CHUONG_TRINH"->p.programIds.getOrDefault(input,id("program",input));default->p.tagIds.getOrDefault(input,id("tag",input));};
        var old=p.get(table,target);boolean exists=old!=null;var before=exists?values(sheet,old,p):Map.<String,String>of();var n=exists?old.deepCopy():p.create(table,target);p.revision(r,n);
        if(exists&&r.cells().entrySet().stream().filter(e->!e.getValue().isBlank()&&!e.getKey().equals("revision")).allMatch(e->e.getValue().equals(before.get(e.getKey())))){
            p.display(sheet,r,input,before,before,true);return;
        }
        switch(sheet){
            case "TRUONG" -> {
                n.put("code",code(input,100));text(n,"name",r.get("ten_truong"),255,false);required(n.path("name").asText(),"Tên trường",255);
                text(n,"website",r.get("website"),2000,true);flag(n,"active",r.get("cong_khai"));
                boolean changedSource=!r.get("nguon_de_an").isBlank()&&!r.get("nguon_de_an").equals(str(n,"admission_plan_url"));
                text(n,"admission_plan_url",r.get("nguon_de_an"),2000,true);yr(n,"admission_plan_year",r.get("nam_de_an"));
                if(changedSource)n.put("admission_plan_verified",false);flag(n,"admission_plan_verified",r.get("da_xac_minh_de_an"));
                if(n.path("admission_plan_verified").asBoolean()&&(!n.hasNonNull("admission_plan_url")||!n.hasNonNull("admission_plan_year")))throw ApiException.invalid("Đề án xác minh cần URL và năm.");
            }
            case "NGANH_DAO_TAO" -> {
                if(!exists)n.put("external_key",input);text(n,"name",r.get("ten_nganh"),255,false);required(n.path("name").asText(),"Tên ngành",255);n.put("normalized_name",CareerWorkbookReader.key(n.path("name").asText()));
                text(n,"official_code",r.get("ma_nganh_chinh_thuc"),30,false);text(n,"source_url",r.get("nguon"),2000,true);yr(n,"data_year",r.get("nam_du_lieu"));flag(n,"verified",r.get("da_xac_minh"));
                if(n.path("verified").asBoolean()&&(!n.hasNonNull("official_code")||!CareerWorkbookReader.validUrl(n.path("source_url").asText())))throw ApiException.invalid("Ngành xác minh cần mã chính thức và nguồn URL.");
                p.majorIds.put(input,target);
            }
            case "NGHE_NGHIEP" -> {
                if(!exists&&!input.matches("\\d{2}-\\d{4}\\.\\d{2}"))throw ApiException.invalid("Mã nghề phải dạng 15-1252.00.");
                if(!exists)n.put("onet_code",input);jsonField(n,"data",r.get("du_lieu_bo_sung"),false);var d=(ObjectNode)n.path("data");if(n.hasNonNull("onet_code"))d.put("onetCode",n.path("onet_code").asText());
                text(d,"nameVi",r.get("ten_tieng_viet"),255,false);text(d,"nameEn",r.get("ten_tieng_anh"),255,false);text(d,"description",r.get("mo_ta"),2000,false);
                for(String k:List.of("nameVi","nameEn","description"))required(d.path(k).asText(),k,k.equals("description")?2000:255);
                if(!r.get("holland").isBlank())d.put("hollandCode",r.get("holland"));String h=d.path("hollandCode").asText();if(!h.matches("[RIASEC]{1,6}")||h.chars().distinct().count()!=h.length())throw ApiException.invalid("Mã Holland gồm R/I/A/S/E/C không lặp.");
                if(!exists||!r.get("holland").isBlank())d.set("codes",mapper.valueToTree(h.chars().mapToObj(c->String.valueOf((char)c)).toList()));
                list(d,"groups",r.get("nhom_nganh"),true);list(d,"majorNames",r.get("nganh_tham_khao"),false);list(d,"skills",r.get("ky_nang"),false);
                if(!d.path("groups").isArray())d.set("groups",mapper.createArrayNode());if(!d.path("majorNames").isArray())d.set("majorNames",mapper.createArrayNode());
                list(d,"stemGroups",r.get("nhom_stem"),false);
                for(var e:Map.of("ky_luong","salaryPeriod","khu_vuc_luong","salaryRegion","nguon_luong","salarySourceUrl","trien_vong","outlook","khu_vuc_trien_vong","outlookRegion","nguon_trien_vong","outlookSourceUrl","nguon","sourceUrl").entrySet())text(d,e.getValue(),r.get(e.getKey()),2000,e.getKey().startsWith("nguon"));
                yr(d,"salaryYear",r.get("nam_luong"));yr(d,"outlookYear",r.get("nam_trien_vong"));yr(d,"dataYear",r.get("nam_du_lieu"));
                for(var e:Map.of("luong_thap_vnd","salaryMinVnd","luong_cao_vnd","salaryMaxVnd").entrySet()){String v=r.get(e.getKey());if(v.equals("#XOA"))d.putNull(e.getValue());else if(!v.isBlank()){if(!v.matches("\\d{1,12}"))throw ApiException.invalid("Lương cần số nguyên VND tối đa 12 chữ số.");d.put(e.getValue(),Long.parseLong(v));}}
                if(d.hasNonNull("salaryMinVnd")!=d.hasNonNull("salaryMaxVnd"))throw ApiException.invalid("Cần cả mức lương thấp và cao.");
                if(d.hasNonNull("salaryMinVnd")){if(d.path("salaryMinVnd").asLong()>d.path("salaryMaxVnd").asLong())throw ApiException.invalid("Lương thấp không được vượt lương cao.");for(String k:List.of("salaryPeriod","salaryRegion","salaryYear","salarySourceUrl"))if(!d.hasNonNull(k)||d.path(k).asText().isBlank())throw ApiException.invalid("Lương cần kỳ, khu vực, năm và nguồn.");if(!d.path("salaryPeriod").asText().equals("MONTH"))throw ApiException.invalid("Kỳ lương cần MONTH (VND/tháng).");}
                flag(n,"published",r.get("cong_khai"));
            }
            case "CHUONG_TRINH" -> {
                if(!r.get("ma_truong").isBlank())n.put("school_id",p.ref(p.schoolIds,r.get("ma_truong"),"Trường"));
                var school=p.get("schools",n.path("school_id").asText());if(school==null)throw ApiException.invalid("Chương trình cần mã trường hợp lệ.");n.put("school",school.path("name").asText()).put("short_name",school.path("code").asText());
                if(r.get("ma_lien_ket_nganh").equals("#XOA"))n.putNull("major_id");else if(!r.get("ma_lien_ket_nganh").isBlank())n.put("major_id",p.ref(p.majorIds,r.get("ma_lien_ket_nganh"),"Ngành"));
                text(n,"major",r.get("ten_chuong_trinh"),255,false);required(n.path("major").asText(),"Tên chương trình",255);
                text(n,"major_code",r.get("ma_nganh"),30,false);if(!n.hasNonNull("major_code"))n.put("major_code","");
                yr(n,"admission_year",r.get("nam_tuyen_sinh"));if(!n.hasNonNull("admission_year"))throw ApiException.invalid("Thiếu năm tuyển sinh.");
                if(!r.get("to_hop").isBlank()){
                    String v=r.get("to_hop");if(v.equals("#XOA"))n.set("subject_groups",mapper.createArrayNode());else if(v.startsWith("["))n.set("subject_groups",array(v));else {
                        var known=new HashMap<String,JsonNode>();for(var entry:CatalogSupplementService.GROUPS.entrySet())known.put(entry.getKey(),mapper.valueToTree(Map.of("code",entry.getKey(),"subjects",entry.getValue())));
                        for(var program:p.state.get("programs").values())for(var g:program.path("subject_groups"))known.putIfAbsent(g.path("code").asText(),g);
                        var groups=mapper.createArrayNode();for(String g:v.split("[;,]")){var found=known.get(g.strip());if(found==null)throw ApiException.invalid("Chưa biết tổ hợp "+g+". Dùng JSON code/subjects để khai ba môn rõ ràng.");groups.add(found.deepCopy());}n.set("subject_groups",groups);
                    }
                }Set<String> seen=new HashSet<>();for(var g:n.path("subject_groups")){if(!g.isObject()||!g.path("code").isTextual()||!seen.add(g.path("code").asText())||!g.path("subjects").isArray()||g.path("subjects").size()!=3)throw ApiException.invalid("Tổ hợp cần danh sách code/subjects (ba môn), không trùng mã.");for(var subject:g.path("subjects"))if(!Set.of("toan","ly","hoa","sinh","van","su","dia","anh","tin","gdktpl","cncongnghiep","cnnongnghiep").contains(subject.asText()))throw ApiException.invalid("Môn trong tổ hợp không hợp lệ.");}
                jsonField(n,"admission_details",r.get("du_lieu_bo_sung"),false);jsonField(n,"holland_profile",r.get("ho_so_holland"),false);
                for(var v:n.path("holland_profile"))if(!v.isNumber()||v.doubleValue()<0||v.doubleValue()>100)throw ApiException.invalid("Hồ sơ Holland chương trình cần điểm từ 0–100.");
                var details=(ObjectNode)n.path("admission_details");String formula=r.get("cong_thuc");String oldFormula=formula(n);
                if(!formula.isBlank()&&!formula.equals(oldFormula)){if(formula.length()>2000||formula.equals("#XOA"))throw ApiException.invalid("Công thức không hợp lệ.");if(details.path("workbook").isObject())((ObjectNode)details.path("workbook")).put("formula",formula);
                    if(Set.of("THPT_STANDARD_30","THPT_MATH_2_NORMALIZED_30","THPT_LITERATURE_2_NORMALIZED_30","THPT_LITERATURE_2_40").contains(formula))details.put("formula",formula).put("method","THPT").put("scale",formula.endsWith("40")?40:30).put("calculationSupported",true);
                    else {details.remove("formula");details.put("calculationSupported",false);if(!details.path("workbook").isObject())details.putObject("workbook").put("formula",formula);}
                }
                String scale=r.get("thang_diem");if(!scale.isBlank()&&!scale.equals(scale(n))){if(!Set.of("30","40").contains(scale))throw ApiException.invalid("Thang THPT cần 30 hoặc 40.");details.put("scale",Integer.parseInt(scale));}
                text(n,"source_url",r.get("nguon"),2000,true);flag(n,"verified",r.get("da_xac_minh"));flag(n,"published",r.get("cong_khai"));p.programIds.put(input,target);
            }
            case "TAG" -> {
                n.put("code",exists?input:code(input,60));text(n,"name",r.get("ten_tag"),160,false);required(n.path("name").asText(),"Tên tag",160);n.put("normalized_name",CareerWorkbookReader.key(n.path("name").asText()));flag(n,"active",r.get("hoat_dong"));
            }
            default -> throw new IllegalArgumentException();
        }
        p.put(table,n);p.display(sheet,r,input,before,values(sheet,n,p),exists);
    }
    private String formula(JsonNode n){var d=n.path("admission_details");return d.hasNonNull("formula")?d.path("formula").asText():d.path("workbook").path("formula").asText();}
    private String scale(JsonNode n){var d=n.path("admission_details");if(d.hasNonNull("scale"))return d.path("scale").asText();String f=formula(n);if(f.equals("THPT_LITERATURE_2_40")||f.replaceAll("\\s+","").equalsIgnoreCase("Vănx2+Toán+TiếngAnh"))return "40";return "";}
    private Map<String,String> values(String sheet,JsonNode n,Plan p){Map<String,String> m=new LinkedHashMap<>();switch(sheet){
        case "TRUONG" -> {m.put("ma_truong",str(n,"code"));m.put("ten_truong",str(n,"name"));m.put("website",str(n,"website"));m.put("cong_khai",str(n,"active").toUpperCase());m.put("nguon_de_an",str(n,"admission_plan_url"));m.put("nam_de_an",str(n,"admission_plan_year"));m.put("da_xac_minh_de_an",str(n,"admission_plan_verified").toUpperCase());}
        case "NGANH_DAO_TAO" -> {m.put("ma_lien_ket",str(n,"id"));m.put("ten_nganh",str(n,"name"));m.put("ma_nganh_chinh_thuc",str(n,"official_code"));m.put("nguon",str(n,"source_url"));m.put("nam_du_lieu",str(n,"data_year"));m.put("da_xac_minh",str(n,"verified").toUpperCase());}
        case "NGHE_NGHIEP" -> {var d=n.path("data");m.put("ma_nghe",n.hasNonNull("onet_code")?str(n,"onet_code"):str(n,"id"));m.put("ten_tieng_viet",str(d,"nameVi"));m.put("ten_tieng_anh",str(d,"nameEn"));m.put("holland",str(d,"hollandCode"));m.put("mo_ta",str(d,"description"));m.put("nhom_nganh",join(d.path("groups")));m.put("nganh_tham_khao",join(d.path("majorNames")));m.put("ky_nang",join(d.path("skills")));m.put("cong_khai",str(n,"published").toUpperCase());m.put("nhom_stem",join(d.path("stemGroups")));
                for(var e:Map.ofEntries(Map.entry("luong_thap_vnd","salaryMinVnd"),Map.entry("luong_cao_vnd","salaryMaxVnd"),Map.entry("ky_luong","salaryPeriod"),Map.entry("khu_vuc_luong","salaryRegion"),Map.entry("nam_luong","salaryYear"),Map.entry("nguon_luong","salarySourceUrl"),Map.entry("trien_vong","outlook"),Map.entry("khu_vuc_trien_vong","outlookRegion"),Map.entry("nam_trien_vong","outlookYear"),Map.entry("nguon_trien_vong","outlookSourceUrl"),Map.entry("nguon","sourceUrl"),Map.entry("nam_du_lieu","dataYear")).entrySet())m.put(e.getKey(),str(d,e.getValue()));
                m.put("du_lieu_bo_sung",d.toString());}
        case "CHUONG_TRINH" -> {return programValues(n,p);}
        case "TAG" -> {m.put("ma_tag",str(n,"code"));m.put("ten_tag",str(n,"name"));m.put("hoat_dong",str(n,"active").toUpperCase());}
        default -> throw new IllegalArgumentException();
    }return m;}
    private Map<String,String> programValues(JsonNode n,Plan p){var m=new LinkedHashMap<String,String>();m.put("ma_lien_ket",str(n,"id"));var s=p.get("schools",n.path("school_id").asText());m.put("ma_truong",s==null?n.path("short_name").asText():s.path("code").asText());m.put("ten_truong",n.path("school").asText());m.put("ma_lien_ket_nganh",str(n,"major_id"));m.put("ten_chuong_trinh",str(n,"major"));m.put("ma_nganh",str(n,"major_code"));m.put("nam_tuyen_sinh",str(n,"admission_year"));m.put("to_hop",str(n,"subject_groups"));m.put("cong_thuc",formula(n));m.put("thang_diem",scale(n));m.put("nguon",str(n,"source_url"));m.put("da_xac_minh",str(n,"verified").toUpperCase());m.put("cong_khai",str(n,"published").toUpperCase());m.put("du_lieu_bo_sung",str(n,"admission_details"));m.put("ho_so_holland",str(n,"holland_profile"));return m;}
    private String assignmentRevision(Plan p,String type,String target){var n=p.get("tag_assignment_versions",type+"|"+target);return n==null?"0":n.path("revision").asText();}
    private void relation(Plan p,String sheet,CatalogV2Workbook.TableRow r){
        boolean career=!sheet.equals("TAG_CHUONG_TRINH"),decision=sheet.equals("LOAI_TRU_GOI_Y");String type=career?"CAREER":"PROGRAM";
        String target=p.ref(career?p.careerIds:p.programIds,r.get(career?"ma_nghe":"ma_chuong_trinh"),career?"Nghề":"Chương trình");
        String other=p.ref(decision?p.programIds:p.tagIds,r.get(decision?"ma_chuong_trinh":"ma_tag"),decision?"Chương trình":"Tag");
        String table=decision?"career_program_decisions":career?"career_tags":"program_tags";String k=target+"|"+other;
        if(!p.seen.add(sheet+":"+k))throw ApiException.invalid("Cặp liên kết bị trùng.");
        if(!r.get("revision").isBlank()&&!r.get("revision").equals(assignmentRevision(p,type,target)))throw ApiException.invalid("Liên kết đã thay đổi so với file xuất. Hãy xuất lại.");
        String op=r.get("thao_tac").toUpperCase(Locale.ROOT);if(op.isBlank())op=decision?"LOAI_TRU":"GAN";
        if(!(decision?Set.of("LOAI_TRU","KHOI_PHUC"):Set.of("GAN","GO")).contains(op))throw ApiException.invalid(decision?"Dùng LOAI_TRU hoặc KHOI_PHUC.":"Dùng GAN hoặc GO.");
        var before=p.get(table,k);ObjectNode after=null;
        if(op.equals("GAN")||op.equals("LOAI_TRU")){after=mapper.createObjectNode().put(career?"career_id":"program_id",target).put(decision?"program_id":"tag_id",other);if(decision)after.put("decision","EXCLUDE");}
        if(!same(before,after)){if(after==null)p.state.get(table).remove(k);else p.put(table,after);p.touchedAssignments.add(type+"|"+target);}
        var a=Map.of("thao_tac",before==null?"Không có":decision?before.path("decision").asText():"Đã gắn");var b=Map.of("thao_tac",after==null?"Không có":decision?"EXCLUDE":"Đã gắn");
        p.display(sheet,r,r.get(career?"ma_nghe":"ma_chuong_trinh")+" / "+r.get(decision?"ma_chuong_trinh":"ma_tag"),a,b,before!=null||after==null);
    }
    private Map<String,String> pointValues(JsonNode point,String program,String location){var m=new LinkedHashMap<String,String>();m.put("ma_chuong_trinh",program);m.put("vi_tri",location);m.put("nam",str(point,"year"));m.put("phuong_thuc",point.path("method").asText("THPT"));m.put("to_hop",str(point,"group"));m.put("thang_diem",str(point,"scale"));m.put("diem",str(point,"score"));m.put("nguon",str(point,"sourceUrl"));m.put("da_xac_minh",str(point,"verified").toUpperCase());m.put("co_the_so_sanh",str(point,"comparable").toUpperCase());m.put("du_lieu_bo_sung",point.toString());return m;}
    private ObjectNode currentPoint(JsonNode p){var n=mapper.createObjectNode().put("year",p.path("benchmark_year").asInt()).put("method","THPT").put("scale",scale(p).equals("40")?40:30);n.set("score",p.path("benchmark"));var d=p.path("admission_details");if(d.has("benchmarkSourceUrl"))n.set("sourceUrl",d.path("benchmarkSourceUrl"));if(d.has("benchmarkVerified"))n.set("verified",d.path("benchmarkVerified"));return n;}
    private void score(Plan p,CatalogV2Workbook.TableRow r){
        String id=p.ref(p.programIds,r.get("ma_chuong_trinh"),"Chương trình");var n=p.get("programs",id).deepCopy();var d=(ObjectNode)n.path("admission_details");String where=r.get("vi_tri");if(where.isBlank())where="WORKBOOK";
        if(!Set.of("WORKBOOK","HISTORY","CURRENT").contains(where))throw ApiException.invalid("vi_tri cần WORKBOOK, HISTORY hoặc CURRENT.");
        int y=year(r.get("nam"));String method=required(r.get("phuong_thuc"),"Phương thức",20).toUpperCase(Locale.ROOT);String group=r.get("to_hop");
        if(!Set.of("THPT","HSA","TSA","SPT","VACT").contains(method))throw ApiException.invalid("Phương thức cần THPT, HSA, TSA, SPT hoặc VACT.");
        if(!where.equals("WORKBOOK")&&!method.equals("THPT"))throw ApiException.invalid("HSA/TSA/SPT/VACT dùng vị trí WORKBOOK.");
        if(!p.seen.add("DIEM:"+id+":"+where+":"+y+":"+method+":"+group))throw ApiException.invalid("Điểm bị trùng chương trình/vị trí/năm/phương thức/tổ hợp.");
        ArrayNode points=null;int index=-1;ObjectNode old=null;
        if(where.equals("CURRENT")){if(n.hasNonNull("benchmark")&&n.path("benchmark_year").asInt()==y)old=currentPoint(n);else if(n.hasNonNull("benchmark"))throw ApiException.invalid("Chương trình đã có mốc hiện tại khác năm; dùng HISTORY để thêm lịch sử.");}
        else {if(where.equals("HISTORY"))points=(ArrayNode)n.path("benchmark_history");else {if(!d.path("workbook").isObject())d.putObject("workbook");var wb=(ObjectNode)d.path("workbook");if(!wb.path("cutoffs").isArray())wb.putArray("cutoffs");points=(ArrayNode)wb.path("cutoffs");}
            for(int i=0;i<points.size();i++){var c=points.get(i);if(c.path("year").asInt()==y&&c.path("method").asText("THPT").equals(method)&&c.path("group").asText().equals(group)){if(old!=null)throw ApiException.invalid("Có nhiều mốc cùng khóa; cần đối chiếu dữ liệu trước khi nhập.");old=(ObjectNode)c;index=i;}}
        }
        Map<String,String> before=old==null?Map.of():pointValues(old,id,where);ObjectNode point=old==null?mapper.createObjectNode():old.deepCopy();
        // A complete unchanged export must preserve missing, unverified and out-of-range legacy cells.
        if(old!=null&&r.cells().entrySet().stream().filter(e->!e.getValue().isBlank()).allMatch(e->e.getValue().equals(before.get(e.getKey())))){p.display("DIEM_CHUAN",r,id+" / "+y+" / "+method+" / "+group,before,before,true);return;}
        if(r.get("diem").equals("#XOA")){
            if(where.equals("CURRENT")){n.putNull("benchmark");n.putNull("benchmark_year");d.remove(List.of("benchmarkSourceUrl","benchmarkVerified"));}
            else if(where.equals("HISTORY")){if(index>=0)points.remove(index);}
            else {point.put("year",y).put("method",method).putNull("score").put("status","MISSING");point.remove("raw");if(index>=0)points.set(index,point);else points.add(point);}
            p.put("programs",n);p.display("DIEM_CHUAN",r,id+" / "+y+" / "+method,before,Map.of("diem","Đã bỏ mốc"),old!=null);return;
        }
        if(!r.get("du_lieu_bo_sung").isBlank())point=object(r.get("du_lieu_bo_sung"));
        point.put("year",y);if(where.equals("WORKBOOK")||point.has("method"))point.put("method",method);if(!group.isBlank())point.put("group",group);
        String scale=r.get("thang_diem");int max=method.equals("HSA")?150:method.equals("TSA")?100:method.equals("THPT")?(scale.isBlank()?point.path("scale").asInt(30):Integer.parseInt(scale)):scale.isBlank()?point.path("scale").asInt():Integer.parseInt(scale);
        if(method.equals("THPT")&&!Set.of(30,40).contains(max)||!scale.isBlank()&&Integer.parseInt(scale)!=max||max<=0||max>10000)throw ApiException.invalid("Thang điểm không phù hợp phương thức.");
        if(!scale.isBlank()||old==null)point.put("scale",max);
        if(!r.get("diem").isBlank()){BigDecimal v;try{v=new BigDecimal(r.get("diem"));}catch(Exception e){throw ApiException.invalid("Điểm cần là số, dùng dấu chấm.");}if(v.signum()<0||v.compareTo(BigDecimal.valueOf(max))>0||v.scale()>2)throw ApiException.invalid("Điểm ngoài thang hoặc quá hai chữ số thập phân.");point.put("score",v);if(where.equals("WORKBOOK"))point.put("status","AVAILABLE").put("raw",r.get("diem"));}
        else if(old==null)throw ApiException.invalid("Mốc mới cần điểm; ô trống không được thay bằng 0.");
        if(y>n.path("admission_year").asInt())throw ApiException.invalid("Năm điểm không được sau năm chương trình.");
        text(point,"sourceUrl",r.get("nguon"),2000,true);flag(point,"verified",r.get("da_xac_minh"));flag(point,"comparable",r.get("co_the_so_sanh"));
        if(where.equals("CURRENT")){n.set("benchmark",point.path("score"));n.put("benchmark_year",y);if(point.has("sourceUrl"))d.set("benchmarkSourceUrl",point.path("sourceUrl"));if(point.has("verified"))d.set("benchmarkVerified",point.path("verified"));}
        else {if(index>=0)points.set(index,point);else points.add(point);if(where.equals("WORKBOOK")&&(method.equals("HSA")||method.equals("TSA")))((ObjectNode)d.path("workbook")).put("catalogImportVersion",CatalogV2Workbook.VERSION);}
        p.put("programs",n);p.display("DIEM_CHUAN",r,id+" / "+y+" / "+method+" / "+group,before,pointValues(point,id,where),old!=null);
    }
    @Transactional(readOnly=true)
    public byte[] rules()throws IOException {
        actor.admin();try(var wb=new org.apache.poi.xssf.usermodel.XSSFWorkbook();var out=new ByteArrayOutputStream()){
            CatalogV2Guide.add(wb);wb.write(out);return out.toByteArray();
        }
    }
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public byte[] export(boolean template)throws IOException {
        actor.admin();try(var wb=CatalogV2Workbook.create();var out=new ByteArrayOutputStream()){
            if(!template){var p=new Plan();for(var pair:Map.of("TRUONG","schools","NGANH_DAO_TAO","majors","NGHE_NGHIEP","careers","CHUONG_TRINH","programs","TAG","catalog_tags").entrySet())for(var n:p.state.get(pair.getValue()).values()){var m=values(pair.getKey(),n,p);if(n.has("revision"))m.put("revision",n.path("revision").asText());CatalogV2Workbook.append(wb,pair.getKey(),m);}
                for(var n:p.state.get("programs").values()){String id=n.path("id").asText();for(var c:n.path("admission_details").path("workbook").path("cutoffs"))CatalogV2Workbook.append(wb,"DIEM_CHUAN",pointValues(c,id,"WORKBOOK"));for(var c:n.path("benchmark_history"))CatalogV2Workbook.append(wb,"DIEM_CHUAN",pointValues(c,id,"HISTORY"));if(n.hasNonNull("benchmark"))CatalogV2Workbook.append(wb,"DIEM_CHUAN",pointValues(currentPoint(n),id,"CURRENT"));}
                for(var n:p.state.get("career_tags").values()){var c=p.get("careers",n.path("career_id").asText());var t=p.get("catalog_tags",n.path("tag_id").asText());CatalogV2Workbook.append(wb,"TAG_NGHE",Map.of("ma_nghe",(c.hasNonNull("onet_code")?c.path("onet_code").asText():c.path("id").asText()),"ma_tag",t.path("code").asText(),"thao_tac","GAN","revision",assignmentRevision(p,"CAREER",n.path("career_id").asText())));}
                for(var n:p.state.get("program_tags").values()){var t=p.get("catalog_tags",n.path("tag_id").asText());CatalogV2Workbook.append(wb,"TAG_CHUONG_TRINH",Map.of("ma_chuong_trinh",n.path("program_id").asText(),"ma_tag",t.path("code").asText(),"thao_tac","GAN","revision",assignmentRevision(p,"PROGRAM",n.path("program_id").asText())));}
                for(var n:p.state.get("career_program_decisions").values())if(n.path("decision").asText().equals("EXCLUDE")){var c=p.get("careers",n.path("career_id").asText());CatalogV2Workbook.append(wb,"LOAI_TRU_GOI_Y",Map.of("ma_nghe",(c.hasNonNull("onet_code")?c.path("onet_code").asText():c.path("id").asText()),"ma_chuong_trinh",n.path("program_id").asText(),"thao_tac","LOAI_TRU","revision",assignmentRevision(p,"CAREER",n.path("career_id").asText())));}
            }
            wb.write(out);return out.toByteArray();
        }
    }
    private ObjectNode current(String table,JsonNode n,boolean lock){if(!KEYS.containsKey(table))throw new IllegalArgumentException();String condition=String.join(" and ",KEYS.get(table).stream().map(k->k+"::text=?").toList());var found=jdbc.queryForList("select to_jsonb(t)::text from "+table+" t where "+condition+(lock?" for update":""),String.class,KEYS.get(table).stream().map(k->n.path(k).asText()).toArray());return found.isEmpty()?null:object(found.getFirst());}
    private void write(String table,JsonNode after,JsonNode identity){
        if(!KEYS.containsKey(table))throw new IllegalArgumentException();var keys=KEYS.get(table);
        if(after==null||after.isNull()){jdbc.update("delete from "+table+" where "+String.join(" and ",keys.stream().map(k->k+"::text=?").toList()),keys.stream().map(k->identity.path(k).asText()).toArray());return;}
        // Field names come exclusively from database snapshots or server-created records, never workbook headers.
        var columns=new ArrayList<String>();after.fieldNames().forEachRemaining(columns::add);for(String c:columns)if(!c.matches("[a-z_]+"))throw new IllegalArgumentException();
        String update=String.join(",",columns.stream().filter(c->!keys.contains(c)).map(c->c+"=excluded."+c).toList());
        jdbc.update("insert into "+table+" ("+String.join(",",columns)+") select "+String.join(",",columns)+" from jsonb_populate_record(null::"+table+",?::jsonb) on conflict ("+String.join(",",keys)+") "+(update.isBlank()?"do nothing":"do update set "+update),after.toString());
    }
    private void lock(){jdbc.execute("select pg_advisory_xact_lock(74310501)");}
    private CareerImportJobEntity job(UUID id){var j=jobs.lockById(id).orElseThrow(ApiException::missing);if(!j.supplements.path("version").asText().equals(CatalogV2Workbook.VERSION))throw ApiException.invalid("Đây không phải lần nhập hợp nhất v2.");return j;}
    private Map<String,Object> summary(CareerImportJobEntity j){return Map.of("id",j.id,"filename",j.filename,"status",j.status,"createdAt",j.createdAt,"changes",java.util.stream.StreamSupport.stream((j.status.equals("PREVIEW")?j.supplements.path("plan"):j.changes).spliterator(),false).filter(c->!c.path("table").asText().equals("tag_assignment_versions")).count());}
    @Transactional(readOnly=true)public List<Map<String,Object>> history(){actor.admin();return jobs.findTop30ByOrderByCreatedAtDesc().stream().filter(j->j.supplements.path("version").asText().equals(CatalogV2Workbook.VERSION)).map(this::summary).toList();}
    @Transactional
    public Object commit(UUID id){var user=actor.admin();lock();var j=job(id);if(j.status.equals("COMMITTED"))return summary(j);if(!j.status.equals("PREVIEW"))throw ApiException.invalid("Lần nhập đã hoàn tác. Hãy xem trước lại.");
        var plan=j.supplements.path("plan");
        if(!same(j.supplements.path("references"),references(plan))||!same(j.supplements.path("plannedDependencies"),dependencies(identities(plan))))throw new ApiException(HttpStatus.CONFLICT,"Dữ liệu tham chiếu hoặc liên kết đã thay đổi sau khi xem trước. Hãy kiểm tra lại file.");
        for(var c:plan){String t=c.path("table").asText();var before=c.path("before");var after=c.path("after");var actual=current(t,before.isNull()?after:before,true);if(!same(actual,before.isNull()?null:before))throw new ApiException(HttpStatus.CONFLICT,"Dữ liệu đã thay đổi sau khi xem trước. Hãy kiểm tra lại file: "+t+" / "+c.path("key").asText());}
        ArrayNode applied=mapper.createArrayNode();
        for(var c:plan){String t=c.path("table").asText();var after=c.path("after");var old=c.path("before");JsonNode value=after.deepCopy();if(value instanceof ObjectNode n&&n.has("revision")&&!t.equals("tag_assignment_versions"))n.put("revision",old.isNull()?0:old.path("revision").asLong()+1);write(t,value,old.isNull()?after:old);var saved=current(t,after.isNull()?old:after,false);var change=(ObjectNode)c.deepCopy();change.set("applied",saved==null?NullNode.instance:saved);applied.add(change);}
        syncCareerLinks(plan,false);
        ((ObjectNode)j.supplements).set("dependencies",dependencies(applied));
        j.changes=applied;j.status="COMMITTED";j.committedAt=Instant.now();jobs.save(j);audit.record(user.id,"CATALOG_V2_IMPORTED",id);return summary(j);
    }
    private void syncCareerLinks(JsonNode plan,boolean restoring){
        for(var c:plan)if(c.path("table").asText().equals("careers")){var row=current("careers",c.path("after"),false);if(row==null)continue;String id=row.path("id").asText();var data=row.path("data");
            jdbc.update("delete from career_group_links where career_id=?",id);
            for(var g:data.path("groups")){String group=g.path("name").asText(),gid=g.path("id").asText();jdbc.update("insert into career_groups(id,name) values (?,?) on conflict do nothing",gid,group);String actual=jdbc.queryForObject("select id from career_groups where name=?",String.class,group);jdbc.update("insert into career_group_links(career_id,group_id) values (?,?) on conflict do nothing",id,actual);}
            // Informational major links are not used for tag matching. Preserve their exact identity unless the names changed.
            var prior=c.path(restoring?"after":"before").path("data").path("majorNames");if(!same(prior,data.path("majorNames"))){jdbc.update("delete from career_major_links where career_id=?",id);for(var m:data.path("majorNames")){String name=m.asText(),norm=CareerWorkbookReader.key(name);UUID mid=UUID.nameUUIDFromBytes(("major:"+norm).getBytes(java.nio.charset.StandardCharsets.UTF_8));jdbc.update("insert into majors(id,name,normalized_name) values (?,?,?) on conflict(normalized_name) do nothing",mid,name,norm);UUID actual=jdbc.queryForObject("select id from majors where normalized_name=?",UUID.class,norm);jdbc.update("insert into career_major_links(career_id,major_id) values (?,?) on conflict do nothing",id,actual);}}
        }
    }
    private ArrayNode identities(JsonNode plan){var result=mapper.createArrayNode();for(var c:plan){var n=(ObjectNode)c.deepCopy();n.set("applied",c.path("after").isNull()?c.path("before"):c.path("after"));result.add(n);}return result;}
    private ArrayNode references(JsonNode plan){
        var result=mapper.createArrayNode();var seen=new HashSet<String>();
        for(var c:plan){String table=c.path("table").asText();JsonNode row=c.path("after").isNull()?c.path("before"):c.path("after");Map<String,String> refs=switch(table){case "programs"->Map.of("school_id","schools","major_id","majors");case "career_tags"->Map.of("career_id","careers","tag_id","catalog_tags");case "program_tags"->Map.of("program_id","programs","tag_id","catalog_tags");case "career_program_decisions"->Map.of("career_id","careers","program_id","programs");default->Map.of();};
            for(var e:new TreeMap<>(refs).entrySet())if(row.hasNonNull(e.getKey())){String id=row.path(e.getKey()).asText();if(!seen.add(e.getValue()+":"+id))continue;var n=mapper.createObjectNode().put("id",id);var actual=current(e.getValue(),n,false);var r=result.addObject().put("table",e.getValue()).put("id",id);r.set("snapshot",actual==null?NullNode.instance:actual);}
        }return result;
    }
    private ArrayNode dependencies(JsonNode changes){
        var result=mapper.createArrayNode();
        for(var c:changes){String root=c.path("table").asText();var row=c.path("applied");if(!row.isObject())continue;
            List<String> relations=switch(root){
                case "schools"->List.of("programs:school_id:id","admission_score_rules:school_id:id","news_schools:school_id:post_id");
                case "majors"->List.of("programs:major_id:id","career_major_links:major_id:career_id");
                case "careers"->List.of("career_tags:career_id:tag_id","career_program_decisions:career_id:program_id,decision","career_major_links:career_id:major_id","career_group_links:career_id:group_id","career_program_links:career_id:program_id");
                case "programs"->List.of("program_tags:program_id:tag_id","career_program_decisions:program_id:career_id,decision","career_program_links:program_id:career_id","news_programs:program_id:post_id");
                case "catalog_tags"->List.of("career_tags:tag_id:career_id","program_tags:tag_id:program_id","news_tags:tag_id:post_id");
                default->List.of();};
            for(String relation:relations){String[] a=relation.split(":");String digest=jdbc.queryForObject("select md5(coalesce(jsonb_agg(to_jsonb(x) order by to_jsonb(x)::text),'[]')::text) from (select "+a[2]+" from "+a[0]+" where "+a[1]+"::text=?) x",String.class,row.path("id").asText());result.addObject().put("root",root).put("id",row.path("id").asText()).put("relation",relation).put("digest",digest);}
        }return result;
    }
    @Transactional
    public Object revert(UUID id){var user=actor.admin();lock();var j=job(id);if(j.status.equals("REVERTED"))return summary(j);if(!j.status.equals("COMMITTED"))throw ApiException.invalid("Chỉ hoàn tác lần nhập đã xác nhận.");
        for(var c:j.changes){String t=c.path("table").asText();var applied=c.path("applied");var actual=current(t,applied.isNull()?c.path("before"):applied,true);if(!same(actual,applied.isNull()?null:applied))throw new ApiException(HttpStatus.CONFLICT,"Dữ liệu đã sửa sau lần nhập. Không thể hoàn tác tự động: "+t);}
        if(!same(j.supplements.path("dependencies"),dependencies(j.changes)))throw new ApiException(HttpStatus.CONFLICT,"Liên kết phụ thuộc đã thay đổi sau lần nhập. Không thể hoàn tác tự động.");
        var changes=new ArrayList<JsonNode>();j.changes.forEach(changes::add);Collections.reverse(changes);
        for(var c:changes){String t=c.path("table").asText();var before=c.path("before");var applied=c.path("applied");JsonNode value=before.deepCopy();
            if(before.isNull()&&Set.of("schools","careers","programs","catalog_tags","majors").contains(t)){var n=(ObjectNode)applied.deepCopy();if(t.equals("schools")||t.equals("catalog_tags"))n.put("active",false);else if(t.equals("careers")||t.equals("programs"))n.put("published",false);else {n.put("verified",false);n.putNull("source_url");}value=n;}
            if(t.equals("tag_assignment_versions")){var n=(ObjectNode)applied.deepCopy();n.put("revision",applied.path("revision").asLong()+1);value=n;}
            else if(value instanceof ObjectNode n&&n.has("revision"))n.put("revision",applied.path("revision").asLong()+1);
            write(t,value,applied.isNull()?before:applied);
        }
        syncCareerLinks(j.changes,true);j.status="REVERTED";jobs.save(j);audit.record(user.id,"CATALOG_V2_REVERTED",id);return summary(j);
    }
}
