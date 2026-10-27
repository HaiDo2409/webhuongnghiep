package vn.edu.huongnghiep;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import vn.edu.huongnghiep.modules.admissions.*;
import vn.edu.huongnghiep.shared.ApiException;

class AdmissionPredictionTest {
    private static BigDecimal n(String v) { return new BigDecimal(v); }
    private final PriorityCalculator priority=new PriorityCalculator();
    private final PriorityCalculator.Priority kv1=new PriorityCalculator.Priority(PriorityCalculator.Region.KV1,PriorityCalculator.Category.NONE,2026);
    private final PriorityCalculator.Priority noPriority=new PriorityCalculator.Priority(PriorityCalculator.Region.KV3,PriorityCalculator.Category.NONE,2026);
    private final SchoolScoreCalculator school=new SchoolScoreCalculator();
    private BenchmarkHistoryService.Point point(int year,String score,boolean verified,boolean comparable) {
        return new BenchmarkHistoryService.Point("A00",year,n(score),"https://example.edu.vn/cutoffs/"+year,verified,comparable);
    }
    @Test void priorityTapersAtBoundaryAndNeverExceedsScale() {
        assertThat(priority.calculate(n("22.49"),n("30"),2026,kv1)).isEqualByComparingTo("0.75");
        assertThat(priority.calculate(n("22.5"),n("30"),2026,kv1)).isEqualByComparingTo("0.75");
        assertThat(priority.calculate(n("27"),n("30"),2026,kv1)).isEqualByComparingTo("0.30");
        assertThat(priority.calculate(n("30"),n("30"),2026,kv1)).isZero();
    }
    @Test void regionExpiresButObjectPriorityDoesNot() {
        var input=new PriorityCalculator.Priority(PriorityCalculator.Region.KV1,PriorityCalculator.Category.UT2,2024);
        assertThat(priority.calculate(n("20"),n("30"),2026,input)).isEqualByComparingTo("1.00");
        var previous=new PriorityCalculator.Priority(PriorityCalculator.Region.KV1,PriorityCalculator.Category.NONE,2025);
        assertThat(priority.calculate(n("20"),n("30"),2026,previous)).isEqualByComparingTo("0.75");
    }
    @Test void fortyPointPriorityUsesEquivalentThirtyPointThreshold() {
        assertThat(priority.calculate(n("36"),n("40"),2026,kv1)).isEqualByComparingTo("0.40");
    }
    @Test void historyUsesOnlyPreviousYear() {
        var result=BenchmarkHistoryService.estimate(2026,"A00",n("26.80"),List.of(point(2025,"27",true,true),point(2024,"26",true,true),point(2023,"25",true,true),point(2026,"30",true,true)));
        assertThat(result.reference()).isEqualByComparingTo("27.00");
        assertThat(result.band()).isEqualTo("NEAR"); // inclusive +0.50 boundary
        assertThat(result.points()).extracting(BenchmarkHistoryService.Point::year).containsExactly(2025);
    }
    @Test void averageUsesOnlyUniqueCompatiblePastYearsAndNeverFillsMissingYearsWithZero() {
        var points=List.of(point(2025,"27",true,true),point(2024,"25",true,true),point(2023,"29",false,true),point(2022,"30",true,false),point(2026,"30",true,true));
        var result=BenchmarkHistoryService.average(2026,"A00",n("26.50"),points);
        assertThat(result.reference()).isEqualByComparingTo("26");
        assertThat(result.points()).extracting(BenchmarkHistoryService.Point::year).containsExactly(2025,2024);
        assertThat(result.band()).isEqualTo("NEAR");
        assertThat(BenchmarkHistoryService.average(2026,"A00",n("25.49"),points).band()).isEqualTo("BELOW");
        assertThat(BenchmarkHistoryService.average(2026,"A00",n("26.51"),points).band()).isEqualTo("ABOVE");
        assertThat(BenchmarkHistoryService.average(2026,"A01",n("28"),points).reference()).isNull();
        assertThat(BenchmarkHistoryService.average(2026,"A00",null,points).band()).isEqualTo("NO_SCORE");
        assertThat(BenchmarkHistoryService.average(2026,"A00",n("27"),List.of(point(2025,"25",true,true),point(2025,"26",true,true))).reference()).isNull();
    }
    @Test void missingUnverifiedAndIncomparableDataNeverBecomeZero() {
        var result=BenchmarkHistoryService.estimate(2026,"A00",n("30"),List.of(point(2025,"27",false,true),point(2024,"26",true,true),point(2023,"25",true,false)));
        assertThat(result.reference()).isNull();assertThat(result.missingYears()).containsExactly(2025);
        assertThat(result.band()).isEqualTo("INSUFFICIENT_DATA");
        assertThat(BenchmarkHistoryService.estimate(2026,"A01",n("30"),List.of(point(2025,"27",true,true))).points()).isEmpty();
    }
    @Test void opportunityBandsUseExplicitHalfPointMargin() {
        var points=List.of(point(2025,"27",true,true),point(2024,"26",true,true),point(2023,"25",true,true));
        assertThat(BenchmarkHistoryService.estimate(2026,"A00",n("25.79"),points).band()).isEqualTo("BELOW");
        assertThat(BenchmarkHistoryService.estimate(2026,"A00",n("27.51"),points).band()).isEqualTo("ABOVE");
        assertThat(BenchmarkHistoryService.estimate(2026,"A00",null,points).band()).isEqualTo("NO_SCORE");
    }
    @Test void halfPointBoundariesAndUnverifiedPreviousYearAreExplicit() {
        var points=List.of(point(2025,"27",true,true));
        for(String score:List.of("26.50","27.50")) assertThat(BenchmarkHistoryService.estimate(2026,"A00",n(score),points).band()).isEqualTo("NEAR");
        assertThat(BenchmarkHistoryService.estimate(2026,"A00",n("26.49"),points).band()).isEqualTo("BELOW");
        assertThat(BenchmarkHistoryService.estimate(2026,"A00",n("27.51"),points).band()).isEqualTo("ABOVE");
        assertThat(BenchmarkHistoryService.estimate(2026,"A00",n("28"),List.of(point(2024,"27",true,true))).reference()).isNull();
        assertThat(BenchmarkHistoryService.estimate(2026,"A00",n("28"),List.of(point(2025,"27",true,false))).reference()).isNull();
        assertThat(BenchmarkHistoryService.estimate(2026,"A00",n("28"),List.of(point(2025,"27",true,true),point(2025,"28",true,true))).reference()).isNull();
    }
    private SchoolScoreCalculator.Input aptitude(String policy,String score,int year) {
        return new SchoolScoreCalculator.Input(policy,year,noPriority,n(score),2026,"ENGLISH",null,null,null,null,null,null,null,true,true);
    }
    @Test void selectedYearNeverUsesAnAverageOrAnotherYearAndClassifiesEveryBoundary() {
        var details=new com.fasterxml.jackson.databind.ObjectMapper().createObjectNode().put("formula","THPT_STANDARD_30").put("method","THPT").put("scale",30);
        var p=new ProgramService.ProgramDto(UUID.randomUUID(),"Trường","TEST","Ngành","001",2026,List.of(new ProgramService.SubjectGroup("A00",List.of("toan","ly","hoa"))),Map.of(),n("28"),2026,"https://example.edu.vn/2026",true,true,0,details,null,null);
        var rows=List.of(point(2025,"27",true,true),point(2024,"25",true,true));
        assertThat(BenchmarkHistoryService.forYear(p,2026,"A00",n("27"),rows).reference()).isEqualByComparingTo("28");
        assertThat(BenchmarkHistoryService.forYear(p,2025,"A00",n("27"),rows).reference()).isEqualByComparingTo("27");
        assertThat(BenchmarkHistoryService.forYear(p,2024,"A00",n("27"),rows).reference()).isEqualByComparingTo("25");
        assertThat(BenchmarkHistoryService.forYear(p,2023,"A00",n("27"),rows).reference()).isNull();
        assertThat(BenchmarkHistoryService.forYear(p,2026,"A01",n("27"),rows).reference()).isNull();
        assertThat(BenchmarkHistoryService.forYear(p,2025,"A00",n("27"),List.of(point(2025,"27",false,true))).reference()).isEqualByComparingTo("27");
        assertThat(BenchmarkHistoryService.forYear(p,2025,"A00",n("27"),List.of(point(2025,"27",true,true),point(2025,"28",true,true))).reference()).isNull();
        for(String value:List.of("26.50","27.50","27.99")) assertThat(BenchmarkHistoryService.forYear(p,2025,"A00",n(value),rows).band()).isEqualTo("NEAR");
        assertThat(BenchmarkHistoryService.forYear(p,2025,"A00",n("26.49"),rows).band()).isEqualTo("BELOW");
        assertThat(BenchmarkHistoryService.forYear(p,2025,"A00",n("28"),rows).band()).isEqualTo("ABOVE");
        details.put("benchmarkVerified",false);
        assertThat(BenchmarkHistoryService.forYear(p,2026,"A00",n("29"),rows).reference()).isEqualByComparingTo("28");
    }
    @Test void workbookCutoffsWithoutSourcesCanBeComparedWithoutChangingVerificationFlags() {
        var mapper=new com.fasterxml.jackson.databind.ObjectMapper();
        var d=mapper.createObjectNode().put("calculationSupported",true);
        var cutoffs=d.putObject("workbook").putArray("cutoffs");
        cutoffs.addObject().put("year",2025).put("method","THPT").put("scale",30).put("score",24.5);
        var p=new ProgramService.ProgramDto(UUID.randomUUID(),"Trường","TEST","Ngành","001",2026,List.of(new ProgramService.SubjectGroup("A01",List.of("toan","ly","anh"))),Map.of(),null,null,null,false,true,0,d,null,null);
        var result=BenchmarkHistoryService.forYear(p,2025,"A01",n("26"),List.of());
        assertThat(result.reference()).isEqualByComparingTo("24.5");assertThat(result.difference()).isEqualByComparingTo("1.5");
        assertThat(result.points().getFirst().verified()).isFalse();assertThat(p.verified()).isFalse();
        assertThat(result.points().getFirst().sourceUrl()).isNull();
        assertThat(BenchmarkHistoryService.forYear(p,2024,"A01",n("26"),List.of()).reference()).isNull();
        assertThat(BenchmarkHistoryService.forYear(p,2025,"A00",n("26"),List.of()).reference()).isNull();
        ((com.fasterxml.jackson.databind.node.ObjectNode)cutoffs.get(0)).put("scale",40);
        assertThat(BenchmarkHistoryService.forYear(p,2025,"A01",n("26"),List.of()).reference()).isNull();
        ((com.fasterxml.jackson.databind.node.ObjectNode)cutoffs.get(0)).put("scale",30);d.put("calculationSupported",false);
        assertThat(BenchmarkHistoryService.forYear(p,2025,"A01",n("26"),List.of()).reference()).isNull();
    }
    @Test void aptitudeUsesSchoolFormulaNotDivisionByExamMaximum() {
        assertThat(school.calculate(aptitude("FTU_HSA_30","100",2026)).totalScore()).isEqualByComparingTo("27.00");
        assertThat(school.calculate(aptitude("FTU_HSA_30","125",2026)).totalScore()).isEqualByComparingTo("28.50");
        assertThat(school.calculate(aptitude("FTU_VACT_30","1025",2026)).totalScore()).isEqualByComparingTo("28.50");
        assertThat(school.calculate(aptitude("FTU_TSA_40","85",2026)).totalScore()).isEqualByComparingTo("38.00");
    }
    @Test void aptitudeRejectsWrongYearPolicyAndScale() {
        assertThatThrownBy(()->school.calculate(aptitude("FTU_HSA_30","151",2026))).isInstanceOf(ApiException.class);
        assertThatThrownBy(()->school.calculate(aptitude("FTU_HSA_30","120",2025))).isInstanceOf(ApiException.class);
        assertThatThrownBy(()->school.calculate(aptitude("HUST_HSA_30","120",2026))).isInstanceOf(ApiException.class);
        assertThat(school.calculate(aptitude("FTU_HSA_30","99",2026)).declaredRequirementsMet()).isFalse();
    }
    private SchoolScoreCalculator.Input transcript(String policy,LocalDate date,List<BigDecimal> math) {
        return new SchoolScoreCalculator.Input(policy,2026,noPriority,null,null,null,Map.of("toan",math,"ly",List.of(n("9"),n("9"),n("9"))),"ly",n("6.5"),date,n("8"),n("8"),"SPECIALIZED",true,true);
    }
    @Test void transcriptUsesSubjectAveragesAndSchoolSpecificIelts() {
        var result=school.calculate(transcript("FTU_TRANSCRIPT_30",LocalDate.of(2025,7,2),List.of(n("8"),n("9"),n("10"))));
        assertThat(result.certificateScore()).isEqualByComparingTo("8.5");assertThat(result.totalScore()).isEqualByComparingTo("26.50");assertThat(result.declaredRequirementsMet()).isTrue();
        assertThat(school.calculate(transcript("FTU_TRANSCRIPT_40",LocalDate.of(2025,7,2),List.of(n("8"),n("9"),n("10")))).totalScore()).isEqualByComparingTo("35.50");
    }
    @Test void certificateExpirationAndMissingGradesAreNotSilentlyAccepted() {
        var input=transcript("FTU_TRANSCRIPT_30",LocalDate.of(2024,7,1),List.of(n("9"),n("9"),n("9")));
        assertThat(school.calculate(input).declaredRequirementsMet()).isFalse();
        assertThatThrownBy(()->school.calculate(transcript("FTU_TRANSCRIPT_30",LocalDate.of(2025,7,2),List.of(n("9"))))).isInstanceOf(ApiException.class);
        assertThatThrownBy(()->SchoolScoreCalculator.ielts(n("6.7"))).isInstanceOf(ApiException.class);
        assertThat(SchoolScoreCalculator.ielts(n("8.5"))).isEqualByComparingTo("10");
    }
}
