package vn.edu.huongnghiep.modules.admissions;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.*;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.huongnghiep.infrastructure.persistence.*;
import vn.edu.huongnghiep.modules.auth.CurrentActor;
import vn.edu.huongnghiep.modules.careers.CareerCatalogService;
import vn.edu.huongnghiep.modules.recommendations.CompatibilityCalculator;
import vn.edu.huongnghiep.shared.ApiException;

@Service
public class ExamRecommendationService {
    public enum Exam { HSA, TSA }
    public enum Band { ABOVE, NEAR, BELOW }
    public enum Sort { SCORE, HOLLAND, BALANCED }
    public record Request(@NotNull Exam exam,@NotNull @DecimalMin("0") @DecimalMax("150") @Digits(integer=3,fraction=2) BigDecimal score,
        @Min(2000) @Max(2100) int referenceYear,@Size(max=255) String query,Band band,Sort sort,UUID quizResultId,
        @Min(0) @Max(1000000) int offset,@Min(1) @Max(50) int limit) {}
    public record Item(ProgramService.ProgramDto program,BigDecimal cutoff,BigDecimal difference,Band band,Double compatibility) {}
    public record Response(Exam exam,int referenceYear,int scale,BigDecimal score,List<Item> items,int total,int offset,boolean hasMore,boolean referenceYearAvailable) {}
    private final ProgramService programs;private final QuizResultRepository results;private final QuizVersionRepository versions;
    private final CurrentActor actor;private final ObjectMapper mapper;private final CareerCatalogService careers;private final RecommendationRunRepository runs;
    public ExamRecommendationService(ProgramService programs,QuizResultRepository results,QuizVersionRepository versions,CurrentActor actor,ObjectMapper mapper,CareerCatalogService careers,RecommendationRunRepository runs){
        this.programs=programs;this.results=results;this.versions=versions;this.actor=actor;this.mapper=mapper;this.careers=careers;this.runs=runs;
    }
    public static int scale(Exam exam){return exam==Exam.HSA?150:100;}
    /** The data owner confirmed these workbook columns contain final comparable scores (01/11/2026).
     * Only an explicitly stored point for the requested method/year is used; verification flags are never changed. */
    public static Optional<BigDecimal> cutoff(JsonNode details,Exam exam,int year){
        if(details==null)return Optional.empty();var w=details.path("workbook");
        if(!w.path("datasetVersion").asText().equals("admissions-35-schools-v1")
            &&!w.path("catalogImportVersion").asText().equals("STEM_COMPASS_CATALOG_V2"))return Optional.empty();
        var found=new ArrayList<JsonNode>();
        for(var c:w.path("cutoffs"))if(c.path("method").asText().equals(exam.name())&&c.path("year").asInt()==year)found.add(c);
        if(found.size()!=1)return Optional.empty();var c=found.getFirst();
        if(!c.path("score").isNumber()||!c.path("status").asText().equals("AVAILABLE"))return Optional.empty();
        if(c.hasNonNull("scale")&&(!c.path("scale").isNumber()||c.path("scale").decimalValue().compareTo(BigDecimal.valueOf(scale(exam)))!=0))return Optional.empty();
        var value=c.path("score").decimalValue();return value.signum()<0||value.compareTo(BigDecimal.valueOf(scale(exam)))>0?Optional.empty():Optional.of(value);
    }
    public static Band band(BigDecimal difference){return Band.valueOf(BenchmarkOrder.band(difference).name());}
    @Transactional
    public Response recommend(Request r,HttpSession session){
        if(r.score().compareTo(BigDecimal.valueOf(scale(r.exam())))>0)throw ApiException.invalid("Điểm "+r.exam()+" cần từ 0 đến "+scale(r.exam())+".");
        var user=actor.optional();Map<String,Double> profile=null;
        if(r.quizResultId()!=null){
            var result=results.findById(r.quizResultId()).orElseThrow(ApiException::missing);
            boolean owned=user!=null&&user.id.equals(result.userId);
            boolean guest=result.userId==null&&result.id.toString().equals(session.getAttribute("quiz-result-HOLLAND"));
            if(result.deletedAt!=null||!owned&&!guest)throw ApiException.missing();
            var quiz=versions.findById(result.quizVersionId).orElseThrow(ApiException::missing);
            if(!quiz.quizType.equals("HOLLAND"))throw ApiException.invalid("Chọn kết quả Holland để sắp xếp theo sở thích.");
            profile=mapper.convertValue(result.normalizedScores,new TypeReference<>(){});
        }
        Sort sort=r.sort()==null?Sort.SCORE:r.sort();
        if(sort!=Sort.SCORE&&profile==null)throw ApiException.invalid("Chọn kết quả Holland để dùng cách sắp xếp này.");
        var fits=profile==null?Map.<UUID,Double>of():careers.programCompatibility(profile);
        var compare=new CompatibilityCalculator();var items=new ArrayList<Item>();
        String query=CareerCatalogService.searchKey(Objects.toString(r.query(),"").strip());
        var candidates=programs.list(false);
        // As with THPT, the reference year selects a cutoff, not an obsolete program edition.
        int programYear=candidates.stream().mapToInt(ProgramService.ProgramDto::admissionYear).max().orElse(r.referenceYear());
        boolean referenceYearAvailable=candidates.stream().filter(p->p.admissionYear()==programYear).anyMatch(p->cutoff(p.admissionDetails(),r.exam(),r.referenceYear()).isPresent());
        for(var p:candidates){
            if(p.admissionYear()!=programYear)continue;
            if(!query.isEmpty()&&!CareerCatalogService.searchKey(p.major()+" "+p.school()+" "+p.shortName()).contains(query))continue;
            var point=cutoff(p.admissionDetails(),r.exam(),r.referenceYear());if(point.isEmpty())continue;
            var difference=r.score().subtract(point.get());Band band=band(difference);
            Double fit=compare.compare(profile,p.hollandProfile());if(fit==null)fit=fits.get(p.id());
            items.add(new Item(p,point.get(),difference,band,fit));
        }
        Comparator<Item> byScore=BenchmarkOrder.comparator(Item::difference,Item::cutoff,r.band()==null?BenchmarkOrder.Preference.NEAR:BenchmarkOrder.Preference.valueOf(r.band().name()));
        Comparator<Item> byFit=Comparator.comparing(Item::compatibility,Comparator.nullsLast(Comparator.reverseOrder()));
        Map<UUID,Integer> scoreRanks=new HashMap<>(),fitRanks=new HashMap<>();
        if(sort==Sort.BALANCED){
            var complete=items.stream().filter(i->i.compatibility()!=null).toList();
            var scores=complete.stream().sorted(byScore).toList();var interests=complete.stream().sorted(byFit).toList();
            for(int i=0;i<complete.size();i++){
                scoreRanks.put(scores.get(i).program().id(),i>0&&byScore.compare(scores.get(i),scores.get(i-1))==0?scoreRanks.get(scores.get(i-1).program().id()):i);
                fitRanks.put(interests.get(i).program().id(),i>0&&Objects.equals(interests.get(i).compatibility(),interests.get(i-1).compatibility())?fitRanks.get(interests.get(i-1).program().id()):i);
            }
        }
        int missing=items.size();Comparator<Item> order=switch(sort){
            case SCORE->byScore;
            case HOLLAND->byFit.thenComparing(byScore);
            case BALANCED->Comparator.comparing((Item i)->!fitRanks.containsKey(i.program().id())).thenComparingInt(i->scoreRanks.getOrDefault(i.program().id(),missing)+fitRanks.getOrDefault(i.program().id(),missing)).thenComparing(byScore).thenComparing(byFit);
        };
        items.sort(order.thenComparing(i->i.program().major()).thenComparing(i->i.program().id()));
        int total=items.size(),offset=Math.min(r.offset(),total),end=Math.min(total,offset+r.limit());
        var response=new Response(r.exam(),r.referenceYear(),scale(r.exam()),r.score(),List.copyOf(items.subList(offset,end)),total,offset,end<total,referenceYearAvailable);
        if(user!=null&&r.offset()==0){
            var run=new RecommendationRunEntity();run.id=UUID.randomUUID();run.userId=user.id;run.quizResultId=r.quizResultId();run.createdAt=Instant.now();
            run.algorithmVersion="final-exam-cutoff-sort-v4";run.inputSnapshot=mapper.valueToTree(r);run.resultSnapshot=mapper.valueToTree(response);runs.save(run);
        }
        return response;
    }
}
