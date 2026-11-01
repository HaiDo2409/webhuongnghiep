package vn.edu.huongnghiep;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import vn.edu.huongnghiep.modules.admissions.*;
import vn.edu.huongnghiep.modules.recommendations.*;
import vn.edu.huongnghiep.infrastructure.persistence.*;
import vn.edu.huongnghiep.modules.auth.CurrentActor;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class WeightedThptScoringTest {
    private final ObjectMapper mapper=new ObjectMapper();
    private static BigDecimal n(String v) { return new BigDecimal(v); }
    private final Map<String,BigDecimal> scores=Map.of("toan",n("8"),"van",n("7"),"anh",n("9"));
    private ProgramService.ProgramDto program(String formula,int scale,String cutoff) {
        var d=mapper.createObjectNode().put("sourceType","USER_WORKBOOK").put("calculationSupported",false);
        var workbook=d.putObject("workbook").put("formula",formula).put("calculationSupported",false);
        workbook.putArray("cutoffs").addObject().put("year",2026).put("method","THPT").put("scale",scale).put("score",n(cutoff));
        return new ProgramService.ProgramDto(UUID.randomUUID(),"Trường thử","TEST","Ngành "+formula,"001",2026,List.of(),Map.of(),null,null,null,false,true,3,d,null,null);
    }
    @Test void suppliedStandardAndWeightedExpressionsUseTheirExactFormulas() {
        var calculator=new SubjectScoreCalculator();
        for(var example:List.of(new String[]{"D01","24","30"},new String[]{"Toán + Văn + Tiếng Anh","24","30"},new String[]{"(Toán x 2 + Văn + Tiếng Anh) x 3/4","24","30"},new String[]{"(Văn x 2 + Toán + Tiếng Anh) x 3/4","23.25","30"},new String[]{"Văn x 2 + Toán + Tiếng Anh","31","40"})) {
            var p=program(example[0],Integer.parseInt(example[2]),"20");
            var result=calculator.best(scores,p).orElseThrow();
            assertThat(result.rawScore()).isEqualByComparingTo(example[1]);assertThat(result.scale()).isEqualTo(Integer.parseInt(example[2]));
            assertThat(result.group()).isEqualTo("D01");
            assertThat(((ObjectNode)p.admissionDetails()).path("calculationSupported").asBoolean()).isFalse();
            var normalized=ThptScoringPlan.normalize(p);
            assertThat(normalized.id()).isEqualTo(p.id());assertThat(normalized.revision()).isEqualTo(3);assertThat(normalized.verified()).isFalse();
        }
    }
    @Test void deferredSubjectsIncompleteFormulasAndMissingMarksNeverBecomeZero() {
        var calculator=new SubjectScoreCalculator();
        for(String formula:List.of("V00","D03","M00","Toán, Ngoại ngữ x 2","Văn, Ngoại ngữ x 2","Toán + Văn"))
            assertThat(calculator.best(scores,program(formula,30,"20"))).isEmpty();
        assertThat(calculator.best(Map.of("toan",n("8"),"anh",n("9")),program("D01",30,"20"))).isEmpty();
    }
    @Test void normalizationKeepsPrecisionUntilFinalPriorityAndScoreRounding() {
        var result=new SubjectScoreCalculator().best(Map.of("toan",n("9.99"),"van",n("9.98"),"anh",n("9.97")),program("(Toán x 2 + Văn + Tiếng Anh) x 3/4",30,"20")).orElseThrow();
        assertThat(result.rawScore()).isEqualByComparingTo("29.9475");
    }
    @Test void workbookFormulaDoesNotOverrideAnExplicitDifferentMethodScaleOrFormula() {
        for(var entry:Map.of("method","HSA","formula","UNKNOWN_FORMULA").entrySet()) {
            var p=program("D01",30,"20");((ObjectNode)p.admissionDetails()).put(entry.getKey(),entry.getValue());
            assertThat(new SubjectScoreCalculator().best(scores,p)).isEmpty();
        }
        var p=program("D01",30,"20");((ObjectNode)p.admissionDetails()).put("scale",40);
        assertThat(new SubjectScoreCalculator().best(scores,p)).isEmpty();
    }
    @Test void weightedCutoffsUseTheSameYearAndScaleAndIgnoreLegacyUnweightedHistory() {
        var p=program("Văn x 2 + Toán + Tiếng Anh",40,"30");
        var legacy=List.of(new BenchmarkHistoryService.Point("D01",2025,n("25"),null,false,true));
        assertThat(BenchmarkHistoryService.forYear(p,2026,"D01",n("31"),legacy).reference()).isEqualByComparingTo("30");
        assertThat(BenchmarkHistoryService.forYear(p,2026,"D01",n("31"),legacy).scale()).isEqualTo(40);
        assertThat(BenchmarkHistoryService.forYear(p,2025,"D01",n("31"),legacy).reference()).isNull();
        ((ObjectNode)p.admissionDetails().path("workbook").path("cutoffs").get(0)).put("scale",30);
        assertThat(BenchmarkHistoryService.forYear(p,2026,"D01",n("31"),legacy).reference()).isNull();
        assertThat(BenchmarkHistoryService.forYear(program("D01",30,"34.66"),2026,"D01",n("27"),List.of()).reference()).isNull();
    }
    @Test void mixedScalesSortOnEquivalentMarginsAndPriorityUsesTheNativeScale() {
        var programs=mock(ProgramService.class);var history=mock(BenchmarkHistoryService.class);
        var service=new RecommendationService(programs,mock(QuizResultRepository.class),mock(QuizVersionRepository.class),mock(RecommendationRunRepository.class),mapper,mock(CurrentActor.class),history,mock(vn.edu.huongnghiep.modules.careers.CareerCatalogService.class));
        var standard=program("D01",30,"22");var weighted=program("Văn x 2 + Toán + Tiếng Anh",40,"28.5");
        when(programs.recommendationCandidates(2026)).thenReturn(List.of(standard,weighted));
        var page=new RecommendationService.Page(0,1,null,false,null,2026);
        var byMargin=service.recommend(new RecommendationService.Request(2026,RecommendationService.Mode.BENCHMARK,null,scores,null,page),new MockHttpSession());
        // +2/30 beats +2.5/40; comparing native margins would incorrectly reverse them.
        assertThat(byMargin.items().getFirst().program().id()).isEqualTo(standard.id());
        var priority=new PriorityCalculator.Priority(PriorityCalculator.Region.KV1,PriorityCalculator.Category.NONE,2026);
        var all=service.recommend(new RecommendationService.Request(2026,RecommendationService.Mode.POINTS,null,scores,priority,new RecommendationService.Page(0,5,null,false,null,2026)),new MockHttpSession());
        var weightedItem=all.items().stream().filter(i->i.program().id().equals(weighted.id())).findFirst().orElseThrow();
        assertThat(weightedItem.rawScore()).isEqualByComparingTo("31");assertThat(weightedItem.priorityScore()).isEqualByComparingTo("0.90");
        assertThat(weightedItem.admissionScore()).isEqualByComparingTo("31.90");assertThat(weightedItem.scoreScale()).isEqualTo(40);
    }
    @Test void futureGraduatesReceiveCurrentPriorityOnBothScalesWithoutChangingProgramYear() {
        var programs=mock(ProgramService.class);var history=mock(BenchmarkHistoryService.class);
        var service=new RecommendationService(programs,mock(QuizResultRepository.class),mock(QuizVersionRepository.class),mock(RecommendationRunRepository.class),mapper,mock(CurrentActor.class),history,mock(vn.edu.huongnghiep.modules.careers.CareerCatalogService.class));
        var standard=program("D01",30,"22");var weighted=program("Văn x 2 + Toán + Tiếng Anh",40,"28.5");
        when(programs.recommendationCandidates(2026)).thenReturn(List.of(standard,weighted));
        for(int graduationYear:List.of(2026,2027,2028,2030,2100)) {
            var priority=new PriorityCalculator.Priority(PriorityCalculator.Region.KV1,PriorityCalculator.Category.UT2,graduationYear);
            var result=service.recommend(new RecommendationService.Request(2026,RecommendationService.Mode.BENCHMARK,null,scores,priority,new RecommendationService.Page(0,5,null,false,null,2026)),new MockHttpSession());
            var normal=result.items().stream().filter(item->item.program().id().equals(standard.id())).findFirst().orElseThrow();
            var doubled=result.items().stream().filter(item->item.program().id().equals(weighted.id())).findFirst().orElseThrow();
            assertThat(normal.priorityScore()).isEqualByComparingTo("1.40");
            assertThat(normal.admissionScore()).isEqualByComparingTo("25.40");
            assertThat(doubled.priorityScore()).isEqualByComparingTo("2.10");
            assertThat(doubled.admissionScore()).isEqualByComparingTo("33.10");
            assertThat(normal.program().admissionYear()).isEqualTo(2026);
            assertThat(normal.estimate().reference()).isEqualByComparingTo("22");
        }
        var expired=new PriorityCalculator.Priority(PriorityCalculator.Region.KV1,PriorityCalculator.Category.UT2,2024);
        var result=service.recommend(new RecommendationService.Request(2026,RecommendationService.Mode.POINTS,null,scores,expired,new RecommendationService.Page(0,5,null,false,null,2026)),new MockHttpSession());
        assertThat(result.items().stream().filter(item->item.program().id().equals(standard.id())).findFirst().orElseThrow().priorityScore()).isEqualByComparingTo("0.80");
    }

}
