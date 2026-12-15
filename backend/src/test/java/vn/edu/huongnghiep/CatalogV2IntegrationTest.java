package vn.edu.huongnghiep;

import com.fasterxml.jackson.databind.*;
import java.io.*;
import java.time.Instant;
import java.util.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.mock.web.MockMultipartFile;
import vn.edu.huongnghiep.infrastructure.persistence.*;
import vn.edu.huongnghiep.modules.careers.CatalogV2Workbook;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;

@SpringBootTest(properties={"app.local-admin-enabled=false","app.seed-enabled=true","spring.datasource.url=${TEST_DATABASE_URL}","spring.datasource.username=${TEST_DATABASE_USERNAME}","spring.datasource.password=${TEST_DATABASE_PASSWORD}"})
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named="LOCAL_POSTGRES_TEST",matches="true")
@Transactional
class CatalogV2IntegrationTest {
    @Autowired MockMvc mvc;@Autowired JdbcTemplate jdbc;@Autowired ObjectMapper mapper;@Autowired UserRepository users;
    UUID admin;String root="/api/admin/catalog-imports";
    @BeforeEach void setup(){var u=new UserEntity();u.id=UUID.randomUUID();u.localUsername="excel_"+u.id.toString().substring(0,16);u.passwordHash="fixture";u.email="excel@example.invalid";u.displayName="Excel QA";u.role="ADMIN";u.active=true;u.createdAt=Instant.now();users.saveAndFlush(u);admin=u.id;}
    private byte[] bytes(XSSFWorkbook wb)throws Exception{try(var out=new ByteArrayOutputStream()){wb.write(out);return out.toByteArray();}}
    private JsonNode preview(byte[] bytes)throws Exception{return mapper.readTree(mvc.perform(multipart(root+"/preview").file(new MockMultipartFile("file","QA.xlsx","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",bytes)).with(user(admin.toString())).with(csrf())).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());}
    private JsonNode valid(byte[] bytes)throws Exception{var n=preview(bytes);assertThat(n.path("errors").size()).as(n.path("errors").toString().substring(0,Math.min(1600,n.path("errors").toString().length()))).isZero();return n;}
    private void commit(JsonNode p)throws Exception{mvc.perform(post(root+"/"+p.path("id").asText()+"/commit").with(user(admin.toString())).with(csrf())).andExpect(status().isOk());}
    private void revert(JsonNode p)throws Exception{mvc.perform(post(root+"/"+p.path("id").asText()+"/revert").with(user(admin.toString())).with(csrf())).andExpect(status().isOk());}
    private Map<String,String> snapshot(){Map<String,String> result=new TreeMap<>();for(String t:List.of("schools","careers","programs","majors","catalog_tags","career_tags","program_tags","career_program_decisions","career_major_links","career_group_links","tag_assignment_versions"))result.put(t,jdbc.queryForObject("select md5(coalesce(jsonb_agg(to_jsonb(x) order by to_jsonb(x)::text),'[]')::text) from "+t+" x",String.class));return result;}
    private void school(XSSFWorkbook wb,String code,String name){CatalogV2Workbook.append(wb,"TRUONG",Map.of("ma_truong",code,"ten_truong",name,"cong_khai","TRUE"));}
    private void tag(XSSFWorkbook wb,String code,String name){CatalogV2Workbook.append(wb,"TAG",Map.of("ma_tag",code,"ten_tag",name,"hoat_dong","TRUE"));}
    private void career(XSSFWorkbook wb){CatalogV2Workbook.append(wb,"NGHE_NGHIEP",Map.of("ma_nghe","99-9999.99","ten_tieng_viet","Nghề thử Excel","ten_tieng_anh","Excel QA","holland","RI","mo_ta","Mô tả nghề thử","nhom_nganh","Nhóm thử","cong_khai","TRUE"));}
    private void program(XSSFWorkbook wb,String key,String formula){CatalogV2Workbook.append(wb,"CHUONG_TRINH",Map.of("ma_lien_ket",key,"ma_truong","QAEXCEL","ten_chuong_trinh","Chương trình thử","nam_tuyen_sinh","2026","cong_thuc",formula,"to_hop","[{\"code\":\"D01\",\"subjects\":[\"toan\",\"van\",\"anh\"]}]","cong_khai","TRUE"));}
    @Test void fullExportReimportIsExactlyNoOpIncludingHiddenProgramsTagsAndWeightedMetadata()throws Exception{
        jdbc.update("update careers set published=false where id=(select id from careers limit 1)");jdbc.update("update programs set published=false where id=(select id from programs limit 1)");
        var before=snapshot();byte[] data=mvc.perform(get(root+"/export").with(user(admin.toString()))).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        try(var wb=new XSSFWorkbook(new ByteArrayInputStream(data))){assertThat(wb.getSheet("NGHE_NGHIEP").getLastRowNum()).isEqualTo(jdbc.queryForObject("select count(*) from careers",Integer.class));assertThat(wb.getSheet("CHUONG_TRINH").getLastRowNum()).isEqualTo(jdbc.queryForObject("select count(*) from programs",Integer.class));assertThat(wb.getSheet("TAG_NGHE").getLastRowNum()).isGreaterThan(0);}
        var p=valid(data);assertThat(p.path("rows")).allSatisfy(r->assertThat(r.path("action").asText()).isEqualTo("UNCHANGED"));commit(p);commit(p);assertThat(snapshot()).isEqualTo(before);
    }
    @Test void oneWorkbookCreatesSchoolsCareersProgramsTagsAndDirectExamScoresThenRevertsSafely()throws Exception{
        JsonNode p;try(var wb=CatalogV2Workbook.create()){school(wb,"QAEXCEL","Trường thử Excel");career(wb);tag(wb,"QA_EXCEL","Tag thử Excel");program(wb,"qa-excel-program","THPT_STANDARD_30");CatalogV2Workbook.append(wb,"DIEM_CHUAN",Map.of("ma_chuong_trinh","qa-excel-program","vi_tri","WORKBOOK","nam","2026","phuong_thuc","HSA","thang_diem","150","diem","123.45"));CatalogV2Workbook.append(wb,"TAG_NGHE",Map.of("ma_nghe","99-9999.99","ma_tag","QA_EXCEL","thao_tac","GAN"));CatalogV2Workbook.append(wb,"TAG_CHUONG_TRINH",Map.of("ma_chuong_trinh","qa-excel-program","ma_tag","QA_EXCEL","thao_tac","GAN"));p=valid(bytes(wb));}
        commit(p);assertThat(jdbc.queryForObject("select count(*) from schools where code='QAEXCEL' and active",Integer.class)).isEqualTo(1);assertThat(jdbc.queryForObject("select count(*) from career_tags c join catalog_tags t on t.id=c.tag_id where t.code='QA_EXCEL'",Integer.class)).isEqualTo(1);
        String details=jdbc.queryForObject("select admission_details::text from programs where major='Chương trình thử' and short_name='QAEXCEL'",String.class);assertThat(vn.edu.huongnghiep.modules.admissions.ExamRecommendationService.cutoff(mapper.readTree(details),vn.edu.huongnghiep.modules.admissions.ExamRecommendationService.Exam.HSA,2026)).contains(new java.math.BigDecimal("123.45"));
        revert(p);assertThat(jdbc.queryForObject("select active from schools where code='QAEXCEL'",Boolean.class)).isFalse();assertThat(jdbc.queryForObject("select count(*) from career_tags c join catalog_tags t on t.id=c.tag_id where t.code='QA_EXCEL'",Integer.class)).isZero();assertThat(jdbc.queryForObject("select published from careers where onet_code='99-9999.99'",Boolean.class)).isFalse();
    }
    @Test void partialSchoolRenameCascadesAndCanBeReverted()throws Exception{
        var s=jdbc.queryForMap("select id,code,name from schools where id in(select school_id from programs) limit 1");String id=s.get("id").toString();String name=s.get("name").toString();JsonNode p;
        try(var wb=CatalogV2Workbook.create()){school(wb,s.get("code").toString(),"Trường đổi tên QA");p=valid(bytes(wb));}
        commit(p);assertThat(jdbc.queryForObject("select count(*) from programs where school_id=? and school<>'Trường đổi tên QA'",Integer.class,UUID.fromString(id))).isZero();revert(p);assertThat(jdbc.queryForObject("select name from schools where id=?",String.class,UUID.fromString(id))).isEqualTo(name);
    }
    @Test void concurrentChangeBlocksWholeCommitAndWholeRevert()throws Exception{
        var s=jdbc.queryForMap("select id,code,name from schools limit 1");JsonNode p;try(var wb=CatalogV2Workbook.create()){school(wb,s.get("code").toString(),"Tên thử đổi");tag(wb,"QA_CONFLICT","Tag không được ghi dở");p=valid(bytes(wb));}
        jdbc.update("update schools set revision=revision+1 where id=?",s.get("id"));mvc.perform(post(root+"/"+p.path("id").asText()+"/commit").with(user(admin.toString())).with(csrf())).andExpect(status().isConflict());assertThat(jdbc.queryForObject("select count(*) from catalog_tags where code='QA_CONFLICT'",Integer.class)).isZero();
        try(var wb=CatalogV2Workbook.create()){tag(wb,"QA_CONFLICT","Tag thử mới");p=valid(bytes(wb));}commit(p);jdbc.update("update catalog_tags set revision=revision+1 where code='QA_CONFLICT'");mvc.perform(post(root+"/"+p.path("id").asText()+"/revert").with(user(admin.toString())).with(csrf())).andExpect(status().isConflict());
    }
    @Test void tagRemovalIsExplicitAndRetainsOtherAssignmentsAndAdminExclusions()throws Exception{
        var c=jdbc.queryForMap("select c.id,c.onet_code from careers c where (select count(*) from career_tags ct where ct.career_id=c.id)>1 limit 1");var tag=jdbc.queryForMap("select t.code from catalog_tags t join career_tags ct on ct.tag_id=t.id where ct.career_id=? limit 1",c.get("id"));int before=jdbc.queryForObject("select count(*) from career_tags where career_id=?",Integer.class,c.get("id"));JsonNode p;
        try(var wb=CatalogV2Workbook.create()){CatalogV2Workbook.append(wb,"TAG_NGHE",Map.of("ma_nghe",c.get("onet_code").toString(),"ma_tag",tag.get("code").toString(),"thao_tac","GO"));p=valid(bytes(wb));}commit(p);assertThat(jdbc.queryForObject("select count(*) from career_tags where career_id=?",Integer.class,c.get("id"))).isEqualTo(before-1);revert(p);assertThat(jdbc.queryForObject("select count(*) from career_tags where career_id=?",Integer.class,c.get("id"))).isEqualTo(before);
    }
    @Test void thpt40AndHsaTsaKeepSeparateScalesAndBlankDoesNotBecomeZero()throws Exception{
        JsonNode p;try(var wb=CatalogV2Workbook.create()){school(wb,"QAEXCEL","Trường điểm QA");program(wb,"qa-score-40","THPT_LITERATURE_2_40");CatalogV2Workbook.append(wb,"DIEM_CHUAN",Map.of("ma_chuong_trinh","qa-score-40","vi_tri","CURRENT","nam","2026","phuong_thuc","THPT","thang_diem","40","diem","35.25"));CatalogV2Workbook.append(wb,"DIEM_CHUAN",Map.of("ma_chuong_trinh","qa-score-40","vi_tri","WORKBOOK","nam","2026","phuong_thuc","TSA","thang_diem","100","diem","65.1"));p=valid(bytes(wb));}commit(p);assertThat(jdbc.queryForObject("select benchmark from programs where short_name='QAEXCEL'",java.math.BigDecimal.class)).isEqualByComparingTo("35.25");
        try(var wb=CatalogV2Workbook.create()){CatalogV2Workbook.append(wb,"DIEM_CHUAN",Map.of("ma_chuong_trinh",jdbc.queryForObject("select id::text from programs where short_name='QAEXCEL'",String.class),"vi_tri","WORKBOOK","nam","2026","phuong_thuc","HSA","thang_diem","150"));assertThat(preview(bytes(wb)).path("errors").size()).isEqualTo(1);}
    }
    @Test void invalidReferencesAndExcelFormulasAreRejectedWithoutCatalogWrites()throws Exception{
        var before=snapshot();try(var wb=CatalogV2Workbook.create()){school(wb,"QAEXCEL","Không được ghi");CatalogV2Workbook.append(wb,"TAG_NGHE",Map.of("ma_nghe","99-9999.99","ma_tag","MISSING"));assertThat(preview(bytes(wb)).path("errors").size()).isGreaterThan(0);}assertThat(snapshot()).isEqualTo(before);
        try(var wb=CatalogV2Workbook.create()){school(wb,"QAEXCEL","Không được ghi");wb.getSheet("TRUONG").getRow(1).getCell(1).setCellFormula("1+1");mvc.perform(multipart(root+"/preview").file(new MockMultipartFile("file","bad.xlsx","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",bytes(wb))).with(user(admin.toString())).with(csrf())).andExpect(status().isUnprocessableEntity());}
    }
    @Test void revertingNewParentIsBlockedIfNewDependentsWereAddedAfterImport()throws Exception{
        JsonNode p;try(var wb=CatalogV2Workbook.create()){school(wb,"QAEXCEL","Trường phụ thuộc QA");p=valid(bytes(wb));}commit(p);
        jdbc.update("update programs set school_id=(select id from schools where code='QAEXCEL'),school='Trường phụ thuộc QA',short_name='QAEXCEL',revision=revision+1 where id=(select id from programs limit 1)");
        mvc.perform(post(root+"/"+p.path("id").asText()+"/revert").with(user(admin.toString())).with(csrf())).andExpect(status().isConflict());
        assertThat(jdbc.queryForObject("select active from schools where code='QAEXCEL'",Boolean.class)).isTrue();
    }
    @Test void legacyImportEndpointsCannotCommitOrUndoV2Jobs()throws Exception{
        JsonNode p;try(var wb=CatalogV2Workbook.create()){tag(wb,"QA_LEGACY","Tag tách lịch sử");p=valid(bytes(wb));}
        mvc.perform(post("/api/admin/career-imports/"+p.path("id").asText()+"/commit").with(user(admin.toString())).with(csrf())).andExpect(status().isUnprocessableEntity());
        commit(p);
        mvc.perform(post("/api/admin/career-imports/"+p.path("id").asText()+"/revert").with(user(admin.toString())).with(csrf())).andExpect(status().isUnprocessableEntity());
    }
    @Test void changingReferencedSchoolAfterPreviewBlocksPointImport()throws Exception{
        var existing=jdbc.queryForMap("select id,school_id from programs where school_id is not null limit 1");JsonNode p;
        try(var wb=CatalogV2Workbook.create()){CatalogV2Workbook.append(wb,"DIEM_CHUAN",Map.of("ma_chuong_trinh",existing.get("id").toString(),"vi_tri","WORKBOOK","nam","2025","phuong_thuc","HSA","thang_diem","150","diem","111.23"));p=valid(bytes(wb));}
        jdbc.update("update schools set revision=revision+1 where id=?",existing.get("school_id"));
        mvc.perform(post(root+"/"+p.path("id").asText()+"/commit").with(user(admin.toString())).with(csrf())).andExpect(status().isConflict());
    }
    @Test void separateRulebookDownloadHasOnlyGuidesAndRequiresAdmin()throws Exception{
        mvc.perform(get(root+"/rules")).andExpect(status().isUnauthorized());
        byte[] bytes=mvc.perform(get(root+"/rules").with(user(admin.toString()))).andExpect(status().isOk()).andExpect(header().string("Content-Disposition",org.hamcrest.Matchers.containsString("Quy_tac_nhap_Excel_v2.xlsx"))).andReturn().getResponse().getContentAsByteArray();
        try(var wb=new XSSFWorkbook(new ByteArrayInputStream(bytes))){assertThat(wb.getNumberOfSheets()).isEqualTo(4);assertThat(wb.getSheet("TRUONG")).isNull();assertThat(wb.getSheet("VI_DU_DUNG_SAI")).isNotNull();assertThat(wb.getSheet("KIEM_TRA_TRUOC_NHAP")).isNotNull();}
        var output=System.getProperty("catalog.rules.output");if(output!=null)java.nio.file.Files.write(java.nio.file.Path.of(output),bytes);
        var u=users.findById(admin).orElseThrow();u.role="STUDENT";users.saveAndFlush(u);mvc.perform(get(root+"/rules").with(user(admin.toString()))).andExpect(status().isForbidden());
    }
    @Test void allEndpointsRequireAdminAndWritesRequireCsrf()throws Exception{
        mvc.perform(get(root+"/export")).andExpect(status().isUnauthorized());var u=users.findById(admin).orElseThrow();u.role="STUDENT";users.saveAndFlush(u);mvc.perform(get(root+"/template").with(user(admin.toString()))).andExpect(status().isForbidden());u.role="ADMIN";users.saveAndFlush(u);mvc.perform(post(root+"/"+UUID.randomUUID()+"/commit").with(user(admin.toString()))).andExpect(status().isForbidden());
    }
}
