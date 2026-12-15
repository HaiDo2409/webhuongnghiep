package vn.edu.huongnghiep;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import vn.edu.huongnghiep.modules.admissions.ExamRecommendationService;
import static vn.edu.huongnghiep.modules.admissions.ExamRecommendationService.*;
import static org.assertj.core.api.Assertions.assertThat;

class ExamRecommendationTest {
    final ObjectMapper mapper=new ObjectMapper();
    ObjectNode context()throws Exception{return (ObjectNode)mapper.readTree("""
      {"workbook":{"datasetVersion":"admissions-35-schools-v1","cutoffs":[
      {"method":"HSA","year":2026,"score":105,"scale":null,"status":"AVAILABLE"},
      {"method":"TSA","year":2026,"score":65,"scale":null,"status":"AVAILABLE"}]}}
      """);}
    @Test void bundledDatasetHasExactly430HsaAnd426TsaFinalScoresAndNoHustTsa()throws Exception{
        JsonNode source;try(var in=new ClassPathResource("seed/admissions-35-schools-v1.json").getInputStream()){source=mapper.readTree(in);}
        int hsa=0,tsa=0;
        for(var row:source.path("programs")){
            var workbook=((ObjectNode)row).deepCopy();workbook.put("datasetVersion",source.path("version").asText());var details=mapper.createObjectNode().set("workbook",workbook);
            if(cutoff(details,Exam.HSA,2026).isPresent())hsa++;
            if(cutoff(details,Exam.TSA,2026).isPresent())tsa++;
            if(row.path("schoolCode").asText().equals("HUST"))assertThat(cutoff(details,Exam.TSA,2026)).isEmpty();
        }
        assertThat(hsa).isEqualTo(430);assertThat(tsa).isEqualTo(426);
    }
    @Test void methodsAndYearsNeverMixAndMissingNeverBecomesZero()throws Exception{
        var d=context();assertThat(cutoff(d,Exam.HSA,2026)).contains(new BigDecimal("105"));assertThat(cutoff(d,Exam.TSA,2026)).contains(new BigDecimal("65"));
        assertThat(cutoff(d,Exam.HSA,2025)).isEmpty();
        ((ObjectNode)d.path("workbook").path("cutoffs").get(0)).putNull("score");assertThat(cutoff(d,Exam.HSA,2026)).isEmpty();
        ((ObjectNode)d.path("workbook").path("cutoffs").get(1)).put("score","GM");assertThat(cutoff(d,Exam.TSA,2026)).isEmpty();
    }
    @Test void explicitIncompatibleScaleUnknownDatasetAndDuplicatePointsAreExcluded()throws Exception{
        var d=context();((ObjectNode)d.path("workbook").path("cutoffs").get(0)).put("scale",30);assertThat(cutoff(d,Exam.HSA,2026)).isEmpty();
        ((ObjectNode)d.path("workbook")).put("datasetVersion","other");assertThat(cutoff(d,Exam.TSA,2026)).isEmpty();
        d=context();((com.fasterxml.jackson.databind.node.ArrayNode)d.path("workbook").path("cutoffs")).add(d.path("workbook").path("cutoffs").get(0).deepCopy());assertThat(cutoff(d,Exam.HSA,2026)).isEmpty();
    }
    @Test void outOfScaleAndUnavailableValuesAreExcluded()throws Exception{
        for(String value:List.of("-1","151")){var d=context();((ObjectNode)d.path("workbook").path("cutoffs").get(0)).put("score",new BigDecimal(value));assertThat(cutoff(d,Exam.HSA,2026)).isEmpty();}
        var d=context();((ObjectNode)d.path("workbook").path("cutoffs").get(1)).put("status","MISSING");assertThat(cutoff(d,Exam.TSA,2026)).isEmpty();
    }
    @Test void historicalPointsAreSelectedByExactExamAndYearWithoutReusing2026()throws Exception{
        var d=context();var points=(com.fasterxml.jackson.databind.node.ArrayNode)d.path("workbook").path("cutoffs");
        points.addObject().put("method","HSA").put("year",2025).put("score",99).put("scale",150).put("status","AVAILABLE");
        points.addObject().put("method","HSA").put("year",2024).put("score",95).put("scale",150).put("status","AVAILABLE");
        points.addObject().put("method","TSA").put("year",2025).put("score",61).put("scale",100).put("status","AVAILABLE");
        points.addObject().put("method","TSA").put("year",2024).put("score",58).put("scale",100).put("status","AVAILABLE");
        assertThat(cutoff(d,Exam.HSA,2025)).contains(new BigDecimal("99"));assertThat(cutoff(d,Exam.HSA,2024)).contains(new BigDecimal("95"));
        assertThat(cutoff(d,Exam.TSA,2025)).contains(new BigDecimal("61"));assertThat(cutoff(d,Exam.TSA,2024)).contains(new BigDecimal("58"));
        assertThat(cutoff(d,Exam.HSA,2023)).isEmpty();assertThat(cutoff(d,Exam.HSA,2026)).contains(new BigDecimal("105"));
        ((ObjectNode)d.path("workbook")).remove("datasetVersion");((ObjectNode)d.path("workbook")).put("catalogImportVersion","STEM_COMPASS_CATALOG_V2");
        assertThat(cutoff(d,Exam.TSA,2024)).contains(new BigDecimal("58"));
    }
    @Test void bandsHaveInclusiveHalfPointBoundaries(){
        assertThat(ExamRecommendationService.band(new BigDecimal("-0.51"))).isEqualTo(Band.BELOW);
        for(String difference:List.of("-0.50","0","0.50"))assertThat(ExamRecommendationService.band(new BigDecimal(difference))).isEqualTo(Band.NEAR);
        assertThat(ExamRecommendationService.band(new BigDecimal("0.51"))).isEqualTo(Band.ABOVE);
    }
}
