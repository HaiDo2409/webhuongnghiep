package vn.edu.huongnghiep.modules.recommendations;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.huongnghiep.infrastructure.persistence.*;
import vn.edu.huongnghiep.modules.admissions.*;
import vn.edu.huongnghiep.modules.auth.CurrentActor;
import vn.edu.huongnghiep.shared.ApiException;

@Service
public class RecommendationService {
    public enum Mode { POINTS, INTEREST, COMBINED, BENCHMARK, BALANCED, ABOVE, NEAR, BELOW }
    public record Page(@Min(0) @Max(1000000) int offset,@Min(1) @Max(50) int limit,
        @Size(max=255) String major,boolean verifiedOnly,UUID programId,@Min(2000) @Max(2100) Integer referenceYear,BenchmarkOrder.Preference preference) {
        public Page(int offset,int limit,String major,boolean verifiedOnly,UUID programId,Integer referenceYear) { this(offset,limit,major,verifiedOnly,programId,referenceYear,null); }
        public Page(int offset,int limit,String major,boolean verifiedOnly,UUID programId) { this(offset,limit,major,verifiedOnly,programId,null,null); }
    }
    public record Request(@Min(2000) @Max(2100) int year, @NotNull Mode mode, UUID quizResultId,
        @NotNull @Size(max=9) Map<String,@NotNull @DecimalMin("0") @DecimalMax("10") BigDecimal> scores,
        @Valid PriorityCalculator.Priority priority,@Valid Page page) {
        public Request(int year,Mode mode,UUID quizResultId,Map<String,BigDecimal> scores,PriorityCalculator.Priority priority) { this(year,mode,quizResultId,scores,priority,null); }
        public Request(int year,Mode mode,UUID quizResultId,Map<String,BigDecimal> scores) { this(year,mode,quizResultId,scores,null); }
    }
    public record Item(ProgramService.ProgramDto program,Double compatibility,BigDecimal rawScore,String bestGroup,
                       BigDecimal rawDifference,List<String> reasons,BigDecimal priorityScore,BigDecimal admissionScore,
                       BenchmarkHistoryService.Estimate estimate,ThptComparisonPolicy.Decision comparison,int scoreScale) {}
    public record Response(UUID id,List<Item> items,String calculationNote,int total,int offset,boolean hasMore) {}
    private final ProgramService programs;
    private final QuizResultRepository results;
    private final QuizVersionRepository versions;
    private final RecommendationRunRepository runs;
    private final ObjectMapper mapper;
    private final CurrentActor actor;
    private final BenchmarkHistoryService history;
    private final vn.edu.huongnghiep.modules.careers.CareerCatalogService careerCatalog;
    private final PriorityCalculator priorities=new PriorityCalculator();
    private final CompatibilityCalculator compatibility=new CompatibilityCalculator();
    private final SubjectScoreCalculator calculator=new SubjectScoreCalculator();
    public RecommendationService(ProgramService programs,QuizResultRepository results,QuizVersionRepository versions,
        RecommendationRunRepository runs,ObjectMapper mapper,CurrentActor actor,BenchmarkHistoryService history,vn.edu.huongnghiep.modules.careers.CareerCatalogService careerCatalog) {
        this.programs=programs;this.results=results;this.versions=versions;this.runs=runs;this.mapper=mapper;this.actor=actor;this.history=history;this.careerCatalog=careerCatalog;
    }
    private static BigDecimal normalized(BigDecimal value,int scale) { return value==null?null:value.multiply(new BigDecimal("30")).divide(BigDecimal.valueOf(scale),12,java.math.RoundingMode.HALF_UP); }
    @Transactional
    public Response recommend(Request request,HttpSession session) {
        if(!ProgramService.SUBJECTS.containsAll(request.scores().keySet())) throw ApiException.invalid("Môn học không hợp lệ.");
        Integer referenceYear=request.page()==null?null:request.page().referenceYear();
        if(referenceYear!=null&&referenceYear>request.year()) throw ApiException.invalid("Năm điểm chuẩn không được sau năm chương trình đang tra.");
        if(request.priority()!=null && request.year()!=2026) throw ApiException.invalid("Quy tắc ưu tiên hiện được đối chiếu cho năm 2026. Chọn năm 2026 hoặc bỏ thông tin ưu tiên.");
        // Future graduates explore existing programs using the current priority rules
        // in their graduation year; program and benchmark years remain unchanged.
        int priorityYear=request.priority()==null?request.year():Math.max(request.year(),request.priority().graduationYear());
        if(request.priority()!=null) priorities.calculate(BigDecimal.ZERO,new BigDecimal("30"),priorityYear,request.priority());
        var user=actor.optional(); Map<String,Double> profile=null;
        if(request.quizResultId()!=null) {
            var result=results.findById(request.quizResultId()).orElseThrow(ApiException::missing);
            if(result.deletedAt!=null) throw ApiException.missing();
            boolean owned=user!=null && user.id.equals(result.userId);
            boolean guest=result.userId==null && result.id.toString().equals(session.getAttribute("quiz-result-HOLLAND"));
            if(!owned && !guest) throw ApiException.missing();
            var quiz=versions.findById(result.quizVersionId).orElseThrow(ApiException::missing);
            if(!quiz.quizType.equals("HOLLAND")) throw ApiException.invalid("Cá nhân hóa xét tuyển cần kết quả Holland.");
            profile=mapper.convertValue(result.normalizedScores,new TypeReference<>(){});
        }
        List<Item> items=new ArrayList<>();
        var careerFits=profile==null?Map.<UUID,Double>of():careerCatalog.programCompatibility(profile);
        for(var candidate:request.page()==null?programs.list(false):programs.recommendationCandidates(request.year())) {
            var p=ThptScoringPlan.normalize(candidate);
            if(p.admissionYear()!=request.year()) continue;
            var page=request.page();
            if(page!=null && ((page.verifiedOnly() && !p.verified()) || (page.programId()!=null && !page.programId().equals(p.id()))
                || (page.major()!=null && !p.major().toLowerCase(Locale.ROOT).contains(page.major().toLowerCase(Locale.ROOT))))) continue;
            Double fit=compatibility.compare(profile,p.hollandProfile());
            if(fit==null)fit=careerFits.get(p.id());
            boolean supported=ThptComparisonPolicy.calculationSupported(p);
            var score=supported?calculator.best(request.scores(),p):Optional.<SubjectScoreCalculator.Score>empty();
            BigDecimal raw=score.map(SubjectScoreCalculator.Score::rawScore).orElse(null);
            int scoreScale=score.map(SubjectScoreCalculator.Score::scale).orElseGet(()->{var r=ThptScoringPlan.resolve(p);return r==null?30:r.scale();});
            BigDecimal priority=raw==null?null:priorities.calculate(raw,BigDecimal.valueOf(scoreScale),priorityYear,request.priority());
            BigDecimal admission=raw==null?null:PriorityCalculator.round(raw.add(priority).min(BigDecimal.valueOf(scoreScale)));
            BigDecimal diff=raw!=null && ThptComparisonPolicy.assess(p).eligible()?raw.subtract(p.benchmark()):null;
            items.add(new Item(p,fit,raw,score.map(SubjectScoreCalculator.Score::group).orElse(null),diff,List.of(),priority,admission,null,null,scoreScale));
        }
        boolean preferenceOrder=Set.of(Mode.ABOVE,Mode.NEAR,Mode.BELOW).contains(request.mode());
        boolean historicalOrder=request.mode()==Mode.BENCHMARK || request.mode()==Mode.BALANCED || request.mode()==Mode.INTEREST || preferenceOrder;
        var rankingHistory=historicalOrder?history.historyFor(items.stream().map(i->i.program().id()).toList()):Map.<UUID,List<BenchmarkHistoryService.Point>>of();
        Map<UUID,BigDecimal> differences=new HashMap<>(),displayDifferences=new HashMap<>(),references=new HashMap<>();
        if(historicalOrder) for(var item:items) {
            var p=item.program(); var d=p.admissionDetails();
            boolean confirmed=ThptComparisonPolicy.calculationSupported(p)&&d!=null&&(d.path("formula").asText().equals("THPT_STANDARD_30")||d.path("calculationSupported").asBoolean(false));
            var rows=confirmed?rankingHistory.getOrDefault(p.id(),List.of()):List.<BenchmarkHistoryService.Point>of();
            var estimate=referenceYear==null?BenchmarkHistoryService.average(request.year(),Objects.toString(item.bestGroup(),""),item.admissionScore(),confirmed&&ThptScoringPlan.resolve(p).formula().equals(ThptScoringPlan.STANDARD)?rows:List.of()):BenchmarkHistoryService.forYear(p,referenceYear,Objects.toString(item.bestGroup(),""),item.admissionScore(),rows);
            var difference=estimate.difference();references.put(p.id(),normalized(estimate.reference(),item.scoreScale()));
            displayDifferences.put(p.id(),difference);differences.put(p.id(),normalized(difference,item.scoreScale()));
        }
        Comparator<Item> byFit=Comparator.comparing(Item::compatibility,Comparator.nullsLast(Comparator.reverseOrder()));
        Comparator<Item> byScore=Comparator.comparing((Item i)->normalized(i.admissionScore(),i.scoreScale()),Comparator.nullsLast(Comparator.reverseOrder()));
        Comparator<Item> byDifference=Comparator.comparing(i->differences.get(i.program().id()),Comparator.nullsLast(Comparator.reverseOrder()));
        var selectedPreference=preferenceOrder?BenchmarkOrder.Preference.valueOf(request.mode().name()):request.page()!=null&&request.page().preference()!=null?request.page().preference():BenchmarkOrder.Preference.NEAR;
        Comparator<Item> byPreference=BenchmarkOrder.comparator(i->displayDifferences.get(i.program().id()),i->references.get(i.program().id()),selectedPreference);
        // Equal weight for the two rank positions; values are never treated as admission probabilities.
        Map<UUID,Integer> fitRanks=new HashMap<>(),pointRanks=new HashMap<>();
        if(request.mode()==Mode.BALANCED) {
            var complete=items.stream().filter(i->i.compatibility()!=null&&differences.get(i.program().id())!=null).toList();
            var fits=complete.stream().sorted(byFit).toList();var points=complete.stream().sorted(byPreference).toList();
            for(int i=0;i<complete.size();i++) {
                fitRanks.put(fits.get(i).program().id(),i>0&&Objects.equals(fits.get(i).compatibility(),fits.get(i-1).compatibility())?fitRanks.get(fits.get(i-1).program().id()):i);
                pointRanks.put(points.get(i).program().id(),i>0&&byPreference.compare(points.get(i),points.get(i-1))==0?pointRanks.get(points.get(i-1).program().id()):i);
            }
        }
        int missingRank=items.size();
        Comparator<Item> order=switch(request.mode()) {
            case POINTS -> byScore;
            case INTEREST -> byFit.thenComparing(byPreference);
            case COMBINED -> Comparator.comparing((Item i)->i.rawScore()==null).thenComparing(byFit).thenComparing(byScore);
            case BENCHMARK -> byDifference.thenComparing(byFit);
            case ABOVE, NEAR, BELOW -> byPreference.thenComparing(byFit);
            case BALANCED -> Comparator.comparing((Item i)->!fitRanks.containsKey(i.program().id()))
                .thenComparingInt(i->fitRanks.getOrDefault(i.program().id(),missingRank)+pointRanks.getOrDefault(i.program().id(),missingRank))
                .thenComparing(byPreference).thenComparing(byFit);
        };
        items.sort(order.thenComparing(i->i.program().major()).thenComparing(i->i.program().id()));
        int total=items.size();
        int offset=request.page()==null?0:Math.min(total,request.page().offset());
        int end=request.page()==null?total:Math.min(total,offset+request.page().limit());
        var selected=items.subList(offset,end);
        var ids=selected.stream().map(i->i.program().id()).toList();
        var histories=historicalOrder?rankingHistory:history.historyFor(ids);
        var details=request.page()==null?Map.<UUID,ProgramService.ProgramDto>of():programs.recommendationDetails(ids);
        List<Item> enriched=new ArrayList<>();
        for(var item:selected) {
            var p=ThptScoringPlan.normalize(details.getOrDefault(item.program().id(),item.program()));
            Double fit=item.compatibility();BigDecimal raw=item.rawScore(),priority=item.priorityScore(),admission=item.admissionScore();
            boolean supported=ThptComparisonPolicy.calculationSupported(p);
            List<String> reasons=new ArrayList<>();
            reasons.add(fit==null?"Chưa có hồ sơ hướng nghiệp đủ để đánh giá.":"Độ tương đồng Holland: "+fit+"/100; không phải xác suất đỗ.");
            if(raw==null) reasons.add(supported?"Chưa đủ điểm cho một tổ hợp ba môn.":"Công thức hoặc thang điểm của chương trình cần rà soát; chỉ hiển thị điểm chuẩn gốc, chưa tự tính điểm xét tuyển cho chương trình này.");
            if(!p.verified()) reasons.add("Nguồn điểm chuẩn chưa được xác minh đầy đủ; hãy đối chiếu thông báo tuyển sinh của trường.");
            if(p.benchmark()!=null) reasons.add("Mốc tham khảo năm "+p.benchmarkYear()+"; chưa kết luận đáp ứng điều kiện.");
            if(p.hollandProfile().isEmpty() && fit!=null)reasons.add("Độ phù hợp ngành là trung bình tối đa ba nghề liên quan có độ tương đồng cao nhất, dựa trên hồ sơ O*NET; không làm thay đổi điểm xét tuyển.");
            if(p.admissionDetails()!=null && p.admissionDetails().hasNonNull("secondaryCriteria"))reasons.add("Tiêu chí phụ khi bằng điểm chuẩn: "+p.admissionDetails().path("secondaryCriteria").asText());
            reasons.add("Tính theo công thức của chương trình, thang "+item.scoreScale()+"; chưa xử lý điểm thưởng hoặc điều kiện phụ.");
            if(priority!=null) reasons.add("Điểm ưu tiên: "+priority+". Ưu tiên khu vực chỉ trong năm tốt nghiệp và năm kế tiếp; giảm dần từ 22,5/30.");
            var historical=histories.getOrDefault(p.id(),List.of());
            var d=p.admissionDetails();
            boolean confirmed=supported&&d!=null&&(d.path("formula").asText().equals("THPT_STANDARD_30")||d.path("calculationSupported").asBoolean(false));
            var estimate=referenceYear==null?BenchmarkHistoryService.average(request.year(),Objects.toString(item.bestGroup(),""),admission,confirmed&&ThptScoringPlan.resolve(p).formula().equals(ThptScoringPlan.STANDARD)?historical:List.of()):BenchmarkHistoryService.forYear(p,referenceYear,Objects.toString(item.bestGroup(),""),admission,confirmed?historical:List.of());
            if((preferenceOrder||request.mode()==Mode.INTEREST||request.mode()==Mode.BALANCED)&&estimate.difference()!=null)
                estimate=new BenchmarkHistoryService.Estimate(estimate.reference(),estimate.difference(),BenchmarkOrder.band(estimate.difference()).name(),estimate.points(),estimate.missingYears(),"Đối chiếu đúng năm, phương thức và thang điểm. Sát mốc trong khoảng −0,5 đến +0,5 điểm, gồm hai biên. Không dự báo trúng tuyển.",estimate.scale());
            enriched.add(new Item(p,fit,raw,item.bestGroup(),estimate.difference(),reasons,priority,admission,estimate,new ThptComparisonPolicy.Decision(estimate.reference()!=null,estimate.note()),item.scoreScale()));
        }
        items=enriched;
        UUID runId=UUID.randomUUID();
        if(user!=null && (request.page()==null || request.page().offset()==0)) {
            var run=new RecommendationRunEntity();run.id=runId;run.userId=user.id;run.quizResultId=request.quizResultId();
            run.inputSnapshot=mapper.valueToTree(request);run.resultSnapshot=mapper.valueToTree(items);run.algorithmVersion=preferenceOrder||request.mode()==Mode.BALANCED||request.mode()==Mode.INTEREST?"thpt-cutoff-sort-v10":referenceYear==null?"thpt-historical-average-v4":"thpt-weighted-input-v8";run.createdAt=Instant.now();runs.save(run);
        }
        return new Response(runId,items,(request.year()==2026?"THPT: tính đúng công thức và thang điểm chương trình, cộng ưu tiên theo thông tin tự khai (quy tắc 2026). ":"Năm này tính theo công thức chương trình, chưa áp dụng ưu tiên. ")+(referenceYear==null?"So với trung bình cộng điểm chuẩn các năm trước đã xác minh tương thích. ":"Đối chiếu đúng điểm chuẩn năm "+referenceYear+", cùng tổ hợp, phương thức, công thức và thang điểm tương thích. ")+"Holland chỉ giúp sắp xếp ngành, không cộng vào điểm; không dự báo trúng tuyển.",total,offset,end<total);
    }
}
