package vn.edu.huongnghiep;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import vn.edu.huongnghiep.modules.admissions.*;

class ThptComparisonPolicyTest {
    private ProgramService.ProgramDto program(Map<String,Object> metadata,boolean verified,String source) {
        return new ProgramService.ProgramDto(UUID.randomUUID(),"Trường thử","TEST","Ngành thử","7480101",2026,List.of(),Map.of(),new BigDecimal("25"),2025,source,verified,true,0,new ObjectMapper().valueToTree(metadata),null,null);
    }
    @Test void knownUnweightedFormulaAndVerifiedCutoffCanBeCompared() {
        assertThat(ThptComparisonPolicy.assess(program(Map.of("formula","THPT_STANDARD_30","method","THPT","scale",30),true,"https://example.edu.vn/cutoff")).eligible()).isTrue();
    }
    @Test void numericScoresAndAFlagCannotOverrideDifferentScaleOrFormula() {
        for(var metadata:List.of(Map.<String,Object>of("calculationSupported",true,"scale",40),Map.<String,Object>of("calculationSupported",true,"formula","MATH_WEIGHT_2"),Map.<String,Object>of("calculationSupported",true,"method","HSA"))){
            var p=program(metadata,true,"https://example.edu.vn/cutoff");assertThat(ThptComparisonPolicy.calculationSupported(p)).isFalse();assertThat(ThptComparisonPolicy.assess(p).eligible()).isFalse();
        }
    }
    @Test void sourceAndVerificationFlagsDoNotBlockSuppliedDataButFormulaIsRequired() {
        assertThat(ThptComparisonPolicy.assess(program(Map.of(),true,"https://example.edu.vn/cutoff")).eligible()).isFalse();
        assertThat(ThptComparisonPolicy.assess(program(Map.of("formula","THPT_STANDARD_30"),false,"https://example.edu.vn/cutoff")).eligible()).isTrue();
        assertThat(ThptComparisonPolicy.assess(program(Map.of("formula","THPT_STANDARD_30"),true,null)).eligible()).isTrue();
        assertThat(ThptComparisonPolicy.assess(program(Map.of("formula","THPT_STANDARD_30","benchmarkVerified",false),true,"https://example.edu.vn/cutoff")).eligible()).isTrue();
    }
}
