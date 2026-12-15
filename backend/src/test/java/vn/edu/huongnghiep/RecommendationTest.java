package vn.edu.huongnghiep;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import vn.edu.huongnghiep.infrastructure.persistence.*;
import vn.edu.huongnghiep.modules.auth.CurrentActor;
import vn.edu.huongnghiep.modules.admissions.*;
import vn.edu.huongnghiep.modules.recommendations.*;
import vn.edu.huongnghiep.shared.ApiException;

class RecommendationTest {
    private final ObjectMapper mapper=new ObjectMapper();
    private final ProgramService programs=mock(ProgramService.class);
    private final QuizResultRepository results=mock(QuizResultRepository.class);
    private final QuizVersionRepository versions=mock(QuizVersionRepository.class);
    private final RecommendationRunRepository runs=mock(RecommendationRunRepository.class);
    private final CurrentActor actor=mock(CurrentActor.class);
    private final BenchmarkHistoryService history=mock(BenchmarkHistoryService.class);
    private final vn.edu.huongnghiep.modules.careers.CareerCatalogService careerCatalog=mock(vn.edu.huongnghiep.modules.careers.CareerCatalogService.class);
    private final RecommendationService service=new RecommendationService(programs,results,versions,runs,mapper,actor,history,careerCatalog);
    private final Map<String,BigDecimal> scores=Map.of("toan",new BigDecimal("8.5"),"ly",new BigDecimal("8"),"hoa",new BigDecimal("9"));
    private ProgramService.ProgramDto program(String name,String dimension) {
        return new ProgramService.ProgramDto(UUID.randomUUID(),"Trường thử","TEST",name,"001",2026,
            List.of(new ProgramService.SubjectGroup("A00",List.of("toan","ly","hoa"))),Map.of(dimension,100.0),new BigDecimal("25"),2024,null,false,true,0);
    }
    private QuizResultEntity result(String dimension) {
        var r=new QuizResultEntity();r.id=UUID.randomUUID();r.quizVersionId=UUID.randomUUID();r.normalizedScores=mapper.valueToTree(Map.of(dimension,100.0));
        var q=new QuizVersionEntity();q.id=r.quizVersionId;q.quizType="HOLLAND";
        when(results.findById(r.id)).thenReturn(Optional.of(r));when(versions.findById(q.id)).thenReturn(Optional.of(q));return r;
    }
    @Test void quizChangesOrderButNeverChangesSubjectScores() {
        var research=program("Nghiên cứu","I");var technical=program("Kỹ thuật","R");
        when(programs.list(false)).thenReturn(List.of(research,technical));
        var session=new MockHttpSession();var r=result("I");session.setAttribute("quiz-result-HOLLAND",r.id.toString());
        var first=service.recommend(new RecommendationService.Request(2026,RecommendationService.Mode.COMBINED,r.id,scores),session);
        var other=result("R");session.setAttribute("quiz-result-HOLLAND",other.id.toString());
        var second=service.recommend(new RecommendationService.Request(2026,RecommendationService.Mode.COMBINED,other.id,scores),session);
        assertThat(first.items().getFirst().program().id()).isEqualTo(research.id());
        assertThat(second.items().getFirst().program().id()).isEqualTo(technical.id());
        assertThat(first.items()).allSatisfy(i->assertThat(i.rawScore()).isEqualByComparingTo("25.5"));
        assertThat(second.items()).allSatisfy(i->assertThat(i.rawScore()).isEqualByComparingTo("25.5"));
        verifyNoInteractions(runs);
    }
    @Test void cannotUseAnotherPersonsResult() {
        var r=result("I");r.userId=UUID.randomUUID();
        assertThatThrownBy(()->service.recommend(new RecommendationService.Request(2026,RecommendationService.Mode.INTEREST,r.id,scores),new MockHttpSession())).isInstanceOf(ApiException.class);
    }
    @Test void missingSubjectsAreNotTreatedAsZero() {
        when(programs.list(false)).thenReturn(List.of(program("Ngành","R")));
        var response=service.recommend(new RecommendationService.Request(2026,RecommendationService.Mode.POINTS,null,Map.of("toan",BigDecimal.TEN)),new MockHttpSession());
        assertThat(response.items().getFirst().rawScore()).isNull();
        assertThat(response.items().getFirst().rawDifference()).isNull();
    }
    @Test void zeroVectorsHaveNoCompatibilityRatherThanNaN() {
        var calc=new CompatibilityCalculator();assertThat(calc.compare(Map.of("R",0.0),Map.of("R",100.0))).isNull();
        assertThat(calc.compare(Map.of("R",100.0),Map.of("R",100.0))).isEqualTo(100);
    }
    @Test void optingOutDoesNotReadOrApplyAnyQuizResult() {
        when(programs.list(false)).thenReturn(List.of(program("Ngành","I")));
        var response=service.recommend(new RecommendationService.Request(2026,RecommendationService.Mode.POINTS,null,scores),new MockHttpSession());
        assertThat(response.items().getFirst().compatibility()).isNull();
        assertThat(response.items().getFirst().rawScore()).isEqualByComparingTo("25.5");
        verifyNoInteractions(results,versions);
    }
    @Test void pagedRankingFetchesDetailsAndHistoryOnlyForTheSelectedPage() {
        var candidates=new ArrayList<ProgramService.ProgramDto>();
        for(int i=0;i<40;i++)candidates.add(program(String.format("Ngành %02d",i),"I"));
        when(programs.recommendationCandidates(2026)).thenReturn(candidates);
        var request=new RecommendationService.Request(2026,RecommendationService.Mode.POINTS,null,scores,null,
            new RecommendationService.Page(15,15,null,false,null));
        var response=service.recommend(request,new MockHttpSession());
        assertThat(response.total()).isEqualTo(40);assertThat(response.offset()).isEqualTo(15);assertThat(response.hasMore()).isTrue();
        assertThat(response.items()).hasSize(15);assertThat(response.items().getFirst().program().major()).isEqualTo("Ngành 15");
        var ids=candidates.subList(15,30).stream().map(ProgramService.ProgramDto::id).toList();
        verify(programs).recommendationDetails(ids);verify(history).historyFor(ids);verify(programs,never()).list(false);
        verifyNoInteractions(runs);
    }
    @Test void selectedYearChangesGlobalSortBeforePagination() {
        var details=mapper.createObjectNode().put("calculationSupported",true);
        var source=List.of(program("A","I"),program("B","R"));
        var candidates=source.stream().map(p->new ProgramService.ProgramDto(p.id(),p.school(),p.shortName(),p.major(),p.majorCode(),p.admissionYear(),p.subjectGroups(),p.hollandProfile(),p.benchmark(),p.benchmarkYear(),p.sourceUrl(),p.verified(),p.published(),p.revision(),details,null,null)).toList();
        when(programs.recommendationCandidates(2026)).thenReturn(candidates);
        when(history.historyFor(anyCollection())).thenReturn(Map.of(
            source.get(0).id(),List.of(new BenchmarkHistoryService.Point("A00",2025,new BigDecimal("20"),"https://example.edu.vn/2025",true,true),new BenchmarkHistoryService.Point("A00",2024,new BigDecimal("28"),"https://example.edu.vn/2024",true,true)),
            source.get(1).id(),List.of(new BenchmarkHistoryService.Point("A00",2025,new BigDecimal("25"),"https://example.edu.vn/2025",true,true),new BenchmarkHistoryService.Point("A00",2024,new BigDecimal("18"),"https://example.edu.vn/2024",true,true))));
        for(int year:List.of(2025,2024)) {
            var response=service.recommend(new RecommendationService.Request(2026,RecommendationService.Mode.BENCHMARK,null,scores,null,new RecommendationService.Page(0,1,null,false,null,year)),new MockHttpSession());
            assertThat(response.items()).hasSize(1);
            assertThat(response.items().getFirst().program().id()).isEqualTo(source.get(year==2025?0:1).id());
            assertThat(response.items().getFirst().estimate().points()).extracting(BenchmarkHistoryService.Point::year).containsExactly(year);
        }
    }
    @Test void historicalAndBalancedSortApplyBeforePaginationAndPutMissingDataLast() {
        var lowFit=program("Điểm cao hơn","R");var highFit=program("Sở thích gần hơn","I");var missing=program("Thiếu mốc","I");
        var details=mapper.createObjectNode().put("calculationSupported",true);
        var candidates=List.of(lowFit,highFit,missing).stream().map(p->new ProgramService.ProgramDto(p.id(),p.school(),p.shortName(),p.major(),p.majorCode(),p.admissionYear(),p.subjectGroups(),p.hollandProfile(),p.benchmark(),p.benchmarkYear(),p.sourceUrl(),p.verified(),p.published(),p.revision(),details,null,null)).toList();
        when(programs.recommendationCandidates(2026)).thenReturn(candidates);
        when(history.historyFor(anyCollection())).thenReturn(Map.of(
            lowFit.id(),List.of(new BenchmarkHistoryService.Point("A00",2025,new BigDecimal("20"),"https://example.edu.vn/2025",true,true)),
            highFit.id(),List.of(new BenchmarkHistoryService.Point("A00",2025,new BigDecimal("25"),"https://example.edu.vn/2025",true,true))));
        var session=new MockHttpSession();var quiz=result("I");session.setAttribute("quiz-result-HOLLAND",quiz.id.toString());
        var page=new RecommendationService.Page(0,1,null,false,null);
        var byPoints=service.recommend(new RecommendationService.Request(2026,RecommendationService.Mode.BENCHMARK,quiz.id,scores,null,page),session);
        assertThat(byPoints.total()).isEqualTo(3);assertThat(byPoints.hasMore()).isTrue();
        assertThat(byPoints.items().getFirst().program().id()).isEqualTo(lowFit.id());
        var byFit=service.recommend(new RecommendationService.Request(2026,RecommendationService.Mode.INTEREST,quiz.id,scores,null,page),session);
        assertThat(byFit.items().getFirst().compatibility()).isEqualTo(100);
        var lastPage=new RecommendationService.Page(2,1,null,false,null);
        var combined=service.recommend(new RecommendationService.Request(2026,RecommendationService.Mode.BALANCED,quiz.id,scores,null,lastPage),session);
        assertThat(combined.items().getFirst().program().id()).isEqualTo(missing.id());
        assertThat(combined.items().getFirst().estimate().reference()).isNull();
    }
    @Test void pointPreferencesKeepEveryProgramAndSortBeforePagingWithoutChangingScores(){
        var details=mapper.createObjectNode().put("calculationSupported",true);
        var candidates=new ArrayList<ProgramService.ProgramDto>();var references=new HashMap<UUID,List<BenchmarkHistoryService.Point>>();
        for(String x:List.of("-2","1","-0.5","0.5","0","0.3","2","-0.1","-1")){
            var p=program("d"+x,"I");candidates.add(new ProgramService.ProgramDto(p.id(),p.school(),p.shortName(),p.major(),p.majorCode(),2026,p.subjectGroups(),p.hollandProfile(),p.benchmark(),p.benchmarkYear(),null,false,true,0,details,null,null));
            references.put(p.id(),List.of(new BenchmarkHistoryService.Point("A00",2025,new BigDecimal("25.5").subtract(new BigDecimal(x)),"https://example.edu.vn/2025",true,true)));
        }
        when(programs.recommendationCandidates(2026)).thenReturn(candidates);when(history.historyFor(anyCollection())).thenReturn(references);
        for(var mode:List.of(RecommendationService.Mode.NEAR,RecommendationService.Mode.ABOVE,RecommendationService.Mode.BELOW)){
            var response=service.recommend(new RecommendationService.Request(2026,mode,null,scores,null,new RecommendationService.Page(0,50,null,false,null,2025)),new MockHttpSession());
            assertThat(response.total()).isEqualTo(9);assertThat(response.items()).allSatisfy(i->assertThat(i.admissionScore()).isEqualByComparingTo("25.5"));
            var expected=candidates.stream().sorted(BenchmarkOrder.<ProgramService.ProgramDto>comparator(p->new BigDecimal(p.major().substring(1)),BenchmarkOrder.Preference.valueOf(mode.name())).thenComparing(ProgramService.ProgramDto::major)).map(ProgramService.ProgramDto::id).toList();
            assertThat(response.items()).extracting(i->i.program().id()).containsExactlyElementsOf(expected);
            var page=service.recommend(new RecommendationService.Request(2026,mode,null,scores,null,new RecommendationService.Page(3,3,null,false,null,2025)),new MockHttpSession());
            assertThat(page.items()).extracting(i->i.program().id()).containsExactlyElementsOf(expected.subList(3,6));
        }
        verifyNoInteractions(results,versions);
        var session=new MockHttpSession();var quiz=result("I");session.setAttribute("quiz-result-HOLLAND",quiz.id.toString());
        for(var preference:BenchmarkOrder.Preference.values()){
            var combined=service.recommend(new RecommendationService.Request(2026,RecommendationService.Mode.BALANCED,quiz.id,scores,null,new RecommendationService.Page(0,50,null,false,null,2025,preference)),session);
            var expected=candidates.stream().sorted(BenchmarkOrder.<ProgramService.ProgramDto>comparator(p->new BigDecimal(p.major().substring(1)),preference).thenComparing(ProgramService.ProgramDto::major)).map(ProgramService.ProgramDto::id).toList();
            assertThat(combined.items()).extracting(i->i.program().id()).containsExactlyElementsOf(expected);
            assertThat(combined.items()).allSatisfy(i->{assertThat(i.compatibility()).isEqualTo(100);assertThat(i.admissionScore()).isEqualByComparingTo("25.5");});
        }
    }
}
