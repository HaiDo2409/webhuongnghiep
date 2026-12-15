package vn.edu.huongnghiep.modules.careers;

import com.fasterxml.jackson.databind.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.boot.*;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** One-time data upgrade. Does not rerun over subsequent administrator edits. */
@Component @Order(60)
public class WorkbookTagBootstrap implements ApplicationRunner {
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;
    public WorkbookTagBootstrap(JdbcTemplate jdbc,ObjectMapper mapper){this.jdbc=jdbc;this.mapper=mapper;}

    @Override @Transactional
    public void run(ApplicationArguments args)throws Exception {
        jdbc.execute("select pg_advisory_xact_lock(74310501)");
        JsonNode source;
        try(var in=new ClassPathResource("seed/workbook-tags-v1.json").getInputStream()){source=mapper.readTree(in);}
        String version=source.path("version").asText();
        if(!jdbc.queryForList("select dataset_key from catalog_dataset_upgrades where dataset_key=?",version).isEmpty())return;
        // An empty installation is populated by the normal seed runners first.
        if(jdbc.queryForObject("select count(*) from careers",Long.class)==0)return;
        Map<String,String> careers=new LinkedHashMap<>();
        Map<Integer,UUID> programs=new LinkedHashMap<>();
        for(var row:source.path("careers")){
            String code=row.path("onetCode").asText();
            var found=jdbc.queryForList("select id from careers where onet_code=?",String.class,code);
            if(found.size()!=1)throw new IllegalStateException("Missing workbook career: "+code);
            careers.put(code,found.getFirst());
        }
        for(var row:source.path("programs")){
            int number=row.path("sourceRow").asInt();
            var found=jdbc.queryForList("select id from programs where admission_details->'workbook'->>'datasetVersion'=? and admission_details->'workbook'->>'sourceRow'=?",UUID.class,source.path("programSource").path("datasetVersion").asText(),Integer.toString(number));
            if(found.size()!=1)throw new IllegalStateException("Missing or ambiguous workbook program row: "+number);
            programs.put(number,found.getFirst());
        }
        // Keep a complete before-image, including news links and revision counters.
        var report=mapper.createObjectNode();
        var before=report.putObject("before");
        for(String table:List.of("catalog_tags","career_tags","program_tags","news_tags","tag_assignment_versions"))
            before.set(table,mapper.valueToTree(jdbc.queryForList("select * from "+table)));
        report.put("careerSource",source.path("sourceFile").asText());
        report.put("programSource",source.path("programSource").path("file").asText());
        Map<String,UUID> tags=new LinkedHashMap<>();
        for(var row:source.path("tags")){
            String name=row.path("name").asText(),code=row.path("code").asText();
            var found=jdbc.queryForList("select id from catalog_tags where normalized_name=?",UUID.class,CareerWorkbookReader.key(name));
            UUID id=found.isEmpty()?UUID.nameUUIDFromBytes(("workbook-tag:"+code).getBytes(StandardCharsets.UTF_8)):found.getFirst();
            if(found.isEmpty())jdbc.update("insert into catalog_tags(id,code,name,normalized_name,active,origin) values (?,?,?,?,true,'WORKBOOK')",id,code,name,CareerWorkbookReader.key(name));
            else jdbc.update("update catalog_tags set name=?,active=true,origin=case when origin='ADMIN' then origin else 'WORKBOOK' end,revision=revision+1 where id=?",name,id);
            tags.put(name,id);
        }
        // Retire the old generated vocabulary; retain custom admin tags and all news relationships.
        jdbc.update("update catalog_tags set active=false,revision=revision+1 where origin='CURATED'");
        for(var row:source.path("careers")){
            String id=careers.get(row.path("onetCode").asText());
            archiveAndClear("CAREER",id);
            for(var name:row.path("tags"))jdbc.update("insert into career_tags(career_id,tag_id) values (?,?) on conflict do nothing",id,Objects.requireNonNull(tags.get(name.asText())));
            bump("CAREER",id);
        }
        for(var row:source.path("programs")){
            UUID id=programs.get(row.path("sourceRow").asInt());
            archiveAndClear("PROGRAM",id);
            jdbc.update("insert into program_tags(program_id,tag_id) values (?,?) on conflict do nothing",id,Objects.requireNonNull(tags.get(row.path("tag").asText())));
            bump("PROGRAM",id.toString());
        }
        report.put("tags",tags.size());report.put("careers",careers.size());report.put("programs",programs.size());
        report.put("programChecksum",source.path("programSource").path("sha256").asText());
        jdbc.update("insert into catalog_dataset_upgrades(dataset_key,checksum,report) values (?,?,?::jsonb)",version,source.path("sha256").asText(),report.toString());
    }
    private void archiveAndClear(String type,Object id){
        boolean career=type.equals("CAREER");String table=career?"career_tags":"program_tags",column=career?"career_id":"program_id";
        // Administrator-created tags are outside this source-data replacement.
        jdbc.update("insert into retired_tag_assignments(entity_type,entity_id,tag_id) select ?,a."+column+"::text,a.tag_id from "+table+" a join catalog_tags t on t.id=a.tag_id where a."+column+"=? and t.origin<>'ADMIN' on conflict do nothing",type,id);
        jdbc.update("delete from "+table+" a using catalog_tags t where a.tag_id=t.id and a."+column+"=? and t.origin<>'ADMIN'",id);
    }
    private void bump(String type,String id){jdbc.update("insert into tag_assignment_versions(entity_type,entity_id,revision) values (?,?,1) on conflict(entity_type,entity_id) do update set revision=tag_assignment_versions.revision+1",type,id);}
}
