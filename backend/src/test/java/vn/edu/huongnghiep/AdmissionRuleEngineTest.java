package vn.edu.huongnghiep;
import java.math.*;import java.util.*;import org.junit.jupiter.api.Test;import static org.junit.jupiter.api.Assertions.*;
import vn.edu.huongnghiep.modules.admissions.rules.*;import static vn.edu.huongnghiep.modules.admissions.rules.AdmissionRuleEngine.*;import vn.edu.huongnghiep.shared.ApiException;
class AdmissionRuleEngineTest {
 Definition rule(String formula){return new Definition(UUID.randomUUID(),"THINKING",2026,"TSA","Nhóm kỹ thuật","https://example.org/policy","Chỉ là dữ liệu thử",new BigDecimal("30"),2,List.of(new Field("tsa","Điểm TSA",BigDecimal.ZERO,new BigDecimal("100"))),formula,List.of(new Case("Điểm giữa",Map.of("tsa",new BigDecimal("80")),new BigDecimal("24"))));}
 @Test void scoreUsesDeclaredScaleAndPrecision(){var r=calculate(rule("tsa*30/100"),Map.of("tsa",new BigDecimal("80")));assertEquals(new BigDecimal("24.00"),r.score());}
 @Test void testCasesMustMatchAndAreRequired(){assertEquals(1,test(rule("tsa*30/100")).size());assertThrows(ApiException.class,()->test(rule("tsa*30/100+1")));}
 @Test void missingOrOutOfRangeInputDoesNotBecomeZero(){for(var values:List.of(Map.<String,BigDecimal>of(),Map.of("tsa",new BigDecimal("101")),Map.of("tsa",new BigDecimal("80"),"extra",BigDecimal.ONE)))assertThrows(ApiException.class,()->calculate(rule("tsa/10"),values));}
 @Test void scoreOutsideScaleIsRejectedInsteadOfClamped(){assertThrows(ApiException.class,()->calculate(rule("tsa"),Map.of("tsa",new BigDecimal("80"))));assertThrows(ApiException.class,()->calculate(rule("-tsa"),Map.of("tsa",BigDecimal.ONE)));}
}
