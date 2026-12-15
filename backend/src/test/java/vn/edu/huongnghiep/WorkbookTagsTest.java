package vn.edu.huongnghiep;

import com.fasterxml.jackson.databind.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import vn.edu.huongnghiep.modules.careers.CareerWorkbookReader;
import static org.assertj.core.api.Assertions.assertThat;

class WorkbookTagsTest {
    @Test void referenceExactlyMatchesAll378CareerRowsAndAll1275ProgramRows()throws Exception {
        var mapper=new ObjectMapper();JsonNode reference,programs;
        try(var in=new ClassPathResource("seed/workbook-tags-v1.json").getInputStream()){reference=mapper.readTree(in);}
        try(var in=new ClassPathResource("seed/admissions-35-schools-v1.json").getInputStream()){programs=mapper.readTree(in);}
        CareerWorkbookReader.Parsed parsed;
        try(var in=new ClassPathResource("seed/careers-source.xlsx").getInputStream()){parsed=new CareerWorkbookReader().read(in.readAllBytes(),null);}
        assertThat(parsed.errors()).isEmpty();
        var expected=new HashMap<String,List<String>>();parsed.rows().forEach(r->expected.put(r.code(),r.groups()));
        Set<String> names=new HashSet<>(),codes=new HashSet<>();
        for(var tag:reference.path("tags")){assertThat(names.add(tag.path("name").asText())).isTrue();assertThat(codes.add(tag.path("code").asText())).isTrue();}
        assertThat(names).hasSize(41);assertThat(reference.path("careers")).hasSize(378);
        Set<String> seen=new HashSet<>();int assignments=0;
        for(var row:reference.path("careers")){
            String code=row.path("onetCode").asText();assertThat(seen.add(code)).isTrue();
            var tags=new ArrayList<String>();row.path("tags").forEach(t->tags.add(t.asText()));
            assertThat(tags).containsExactlyElementsOf(expected.get(code));assertThat(names).containsAll(tags);assignments+=tags.size();
        }
        assertThat(assignments).isEqualTo(793);
        Map<Integer,JsonNode> expectedPrograms=new HashMap<>();programs.path("programs").forEach(r->expectedPrograms.put(r.path("sourceRow").asInt(),r));
        Set<String> usedTags=new HashSet<>();Set<Integer> sourceRows=new HashSet<>();
        for(var row:reference.path("programs")){
            int number=row.path("sourceRow").asInt();assertThat(sourceRows.add(number)).isTrue();
            var original=expectedPrograms.get(number);assertThat(original).isNotNull();
            for(String field:List.of("school","major"))assertThat(row.path(field)).isEqualTo(original.path(field));
            assertThat(row.path("tag")).isEqualTo(original.path("group"));usedTags.add(row.path("tag").asText());
        }
        assertThat(sourceRows).hasSize(1275);assertThat(usedTags).hasSize(38);assertThat(names).containsAll(usedTags);
    }
}
