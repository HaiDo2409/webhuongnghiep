package vn.edu.huongnghiep;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import vn.edu.huongnghiep.infrastructure.persistence.ProgramEntity;
import vn.edu.huongnghiep.modules.admissions.MajorCodeRegistry;

class MajorCodeRegistryTest {
    private final ObjectMapper mapper=new ObjectMapper();
    private final MajorCodeRegistry registry=new MajorCodeRegistry(mapper);
    MajorCodeRegistryTest()throws Exception{}
    @Test void exactNamesAndExplicitParentMajorsUseTheOfficialRegistry() {
        assertThat(registry.resolve("TEST","(3) Công nghệ thông tin (Chất lượng cao)",2026).path("code").asText()).isEqualTo("7480201");
        assertThat(registry.resolve("TEST","Thiết kế ứng dụng (thuộc ngành Công nghệ thông tin)",2026).path("code").asText()).isEqualTo("7480201");
        assertThat(registry.resolve("TEST","Quản lí giáo dục",2026).path("code").asText()).isEqualTo("7140114");
        assertThat(registry.resolve("TEST","Huấn luyện thể thao",2026).path("code").asText()).isEqualTo("7810302");
    }
    @Test void ajcSpecializationUsesThePoliticalScienceBaseMajorAndRegistrySource() {
        var r=registry.resolve("AJC","Chính trị học, chuyên ngành Công tác tư tưởng - văn hóa",2026);
        assertThat(r.path("code").asText()).isEqualTo("7310201");assertThat(r.path("matchType").asText()).isEqualTo("BASE_MAJOR");assertThat(r.path("sourceUrl").asText()).startsWith("https://congbaocdn.chinhphu.vn/");assertThat(r.path("sourceYear").asInt()).isEqualTo(2022);
    }
    @Test void unknownAmbiguousMixedProgramsAndOtherAdmissionYearsAreNotGuessed() {
        for(String name:new String[]{"Ngành chưa rõ","Công nghệ thông tin và Truyền thông đa phương tiện","GD Mầm non - SP Tiếng Anh","Khoa học máy tính (ngành Công nghệ thông tin)"})assertThat(registry.resolve("TEST",name,2026)).as(name).isNull();
        assertThat(registry.resolve("TEST","Công nghệ thông tin",2027)).isNull();
    }
    @Test void enrichmentIsIdempotentAndPreservesIdentifiersScoresAndVerification() {
        var p=new ProgramEntity();p.id=UUID.randomUUID();p.majorId=UUID.randomUUID();p.major="Kế toán";p.majorCode="FILE-801";p.shortName="TEST";p.admissionYear=2026;p.verified=false;p.benchmark=new BigDecimal("25.45");p.sourceUrl="https://example.org/original-benchmark";p.admissionDetails=mapper.createObjectNode().put("calculationSupported",false);p.benchmarkHistory=mapper.createArrayNode().add(mapper.createObjectNode().put("year",2024).put("score",24));
        var id=p.id;var majorId=p.majorId;var history=p.benchmarkHistory.deepCopy();
        assertThat(registry.enrich(p)).isTrue();assertThat(p.majorCode).isEqualTo("7340301");assertThat(p.admissionDetails.path("originalImportCode").asText()).isEqualTo("FILE-801");
        assertThat(p.id).isEqualTo(id);assertThat(p.majorId).isEqualTo(majorId);assertThat(p.benchmarkHistory).isEqualTo(history);assertThat(p.benchmark).isEqualByComparingTo("25.45");assertThat(p.sourceUrl).isEqualTo("https://example.org/original-benchmark");assertThat(p.verified).isFalse();assertThat(p.admissionDetails.path("calculationSupported").asBoolean()).isFalse();assertThat(registry.enrich(p)).isFalse();
        p.majorCode="CUSTOM-01";assertThat(registry.enrich(p)).isFalse();
    }
}
