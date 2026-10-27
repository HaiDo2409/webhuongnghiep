package vn.edu.huongnghiep.modules.admissions;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import org.springframework.boot.*;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.huongnghiep.infrastructure.persistence.ProgramRepository;

/** Works with SEED_ENABLED=false too; changes codes only and keeps original import identifiers. */
@Component @Order(60)
public class MajorCodeEnrichment implements ApplicationRunner {
    private final ProgramRepository programs;private final MajorCodeRegistry registry;private final JdbcTemplate jdbc;private final ObjectMapper mapper;
    public MajorCodeEnrichment(ProgramRepository programs,MajorCodeRegistry registry,JdbcTemplate jdbc,ObjectMapper mapper){this.programs=programs;this.registry=registry;this.jdbc=jdbc;this.mapper=mapper;}
    @Override @Transactional public void run(ApplicationArguments args)throws Exception {
        jdbc.execute("select pg_advisory_xact_lock(74310501)");
        int changed=0;Map<String,Integer> counts=new TreeMap<>();
        for(var p:programs.findAll())if(registry.enrich(p)){
            programs.save(p);changed++;counts.merge(p.shortName,1,Integer::sum);
            if(p.majorId!=null)jdbc.update("update majors set official_code=?,source_url=coalesce(nullif(source_url,''),?),data_year=coalesce(data_year,?) where id=? and official_code is null",p.majorCode,p.admissionDetails.path("majorCodeReference").path("sourceUrl").asText(),p.admissionDetails.path("majorCodeReference").path("sourceYear").asInt(),p.majorId);
        }
        programs.flush();
        if(changed>0)jdbc.update("insert into catalog_dataset_upgrades(dataset_key,checksum,report) values (?,?,?::jsonb) on conflict(dataset_key) do update set report=catalog_dataset_upgrades.report || excluded.report,applied_at=now()",registry.version(),registry.checksum(),mapper.writeValueAsString(Map.of("updatedPrograms",changed,"schools",counts,"preservedImportCodes",true,"benchmarkVerificationUnchanged",true)));
    }
}
