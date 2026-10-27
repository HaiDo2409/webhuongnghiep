package vn.edu.huongnghiep.modules.admissions;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.net.URI;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.huongnghiep.infrastructure.persistence.*;
import vn.edu.huongnghiep.modules.auth.CurrentActor;
import vn.edu.huongnghiep.shared.*;

@Service
public class BenchmarkHistoryService {
    public record Point(@NotBlank @Size(max=20) String group, @Min(2000) @Max(2100) int year,
        @NotNull @DecimalMin("0") @DecimalMax("40") BigDecimal score,
        @NotBlank @Size(max=2000) String sourceUrl, boolean verified, boolean comparable) {}
    public record Input(long revision, @NotNull @Size(max=60) List<@Valid Point> points) {}
    public record Data(UUID programId,long revision,List<Point> points) {}
    public record Estimate(BigDecimal reference,BigDecimal difference,String band,List<Point> points,List<Integer> missingYears,String note,int scale) {
        public Estimate(BigDecimal reference,BigDecimal difference,String band,List<Point> points,List<Integer> missingYears,String note) { this(reference,difference,band,points,missingYears,note,30); }
    }
    private final ProgramRepository programs;
    private final ObjectMapper mapper;
    private final CurrentActor actor;
    private final AuditService audit;
    public BenchmarkHistoryService(ProgramRepository programs,ObjectMapper mapper,CurrentActor actor,AuditService audit) {
        this.programs=programs;this.mapper=mapper;this.actor=actor;this.audit=audit;
    }
    private List<Point> points(ProgramEntity p) {
        return p.benchmarkHistory==null?List.of():mapper.convertValue(p.benchmarkHistory,new TypeReference<>(){});
    }
    @Transactional(readOnly=true)
    public Data get(UUID id) { actor.admin();var p=programs.findById(id).orElseThrow(ApiException::missing);return new Data(id,p.revision,points(p)); }
    @Transactional
    public Data save(UUID id,Input input) {
        var user=actor.admin();var p=programs.findById(id).orElseThrow(ApiException::missing);
        if(p.revision!=input.revision()) throw new ApiException(org.springframework.http.HttpStatus.CONFLICT,"Chương trình đã thay đổi. Hãy tải lại trước khi lưu lịch sử.");
        var groups=mapper.convertValue(p.subjectGroups,new TypeReference<List<ProgramService.SubjectGroup>>(){});
        Set<String> seen=new HashSet<>();
        for(var point:input.points()) {
            if(point.score().compareTo(new BigDecimal("30"))>0 || point.year()>=p.admissionYear || groups.stream().noneMatch(g->g.code().equals(point.group())) || !seen.add(point.group()+":"+point.year()))
                throw ApiException.invalid("Lịch sử cần đúng tổ hợp, không trùng năm và trước năm dự tuyển.");
            try { var uri=URI.create(point.sourceUrl());if((!"http".equals(uri.getScheme()) && !"https".equals(uri.getScheme())) || uri.getHost()==null) throw new IllegalArgumentException(); }
            catch(IllegalArgumentException e) { throw ApiException.invalid("Nguồn lịch sử phải là URL HTTP/HTTPS hợp lệ."); }
        }
        p.benchmarkHistory=mapper.valueToTree(input.points());programs.saveAndFlush(p);audit.record(user.id,"BENCHMARK_HISTORY_UPDATED",p.id);
        return new Data(p.id,p.revision,points(p));
    }
    @Transactional(readOnly=true)
    public Map<UUID,List<Point>> publishedHistory() {
        Map<UUID,List<Point>> result=new HashMap<>();
        for(var p:programs.findByPublishedTrueOrderBySchoolAscMajorAsc()) result.put(p.id,points(p));
        return result;
    }
    @Transactional(readOnly=true)
    public Map<UUID,List<Point>> historyFor(Collection<UUID> ids) {
        Map<UUID,List<Point>> result=new HashMap<>();
        programs.findAllById(ids).forEach(p->result.put(p.id,points(p)));
        return result;
    }
    public static Estimate estimate(int year,String group,BigDecimal score,List<Point> history) {
        List<Point> selected=new ArrayList<>();List<Integer> missing=new ArrayList<>();
        for(int offset=1;offset<=1;offset++) {
            int expected=year-offset;
            var matches=history.stream().filter(p->p.year()==expected && p.group().equals(group) && p.verified() && p.comparable() && validSource(p.sourceUrl()) && p.score()!=null && p.score().signum()>=0 && p.score().compareTo(new BigDecimal("30"))<=0).toList();
            var point=matches.size()==1?Optional.of(matches.getFirst()):Optional.<Point>empty();
            if(point.isPresent()) selected.add(point.get());else missing.add(expected);
        }
        if(!missing.isEmpty()) return new Estimate(null,null,"INSUFFICIENT_DATA",selected,missing,"Chưa có mốc năm trước cùng tổ hợp, phương thức THPT thang 30 không hệ số đã xác minh và xác nhận tương thích.");
        BigDecimal reference=PriorityCalculator.round(selected.getFirst().score());
        BigDecimal difference=score==null?null:PriorityCalculator.round(score.subtract(reference));
        String band=difference==null?"NO_SCORE":difference.compareTo(new BigDecimal("-0.5"))<0?"BELOW":difference.compareTo(new BigDecimal("0.5"))>0?"ABOVE":"NEAR";
        return new Estimate(reference,difference,band,selected,List.of(),"So với mốc năm trước. Sát mốc khi chênh lệch trong khoảng −0,5 đến +0,5 điểm trên thang 30, bao gồm hai đầu mút. Không dự báo trúng tuyển.");
    }
    public static Estimate average(int year,String group,BigDecimal score,List<Point> history) {
        var byYear=history.stream().filter(p->p.year()<year && p.group().equals(group))
            .collect(java.util.stream.Collectors.groupingBy(Point::year));
        var selected=byYear.values().stream().filter(rows->rows.size()==1).map(List::getFirst)
            .filter(p->p.verified() && p.comparable() && validSource(p.sourceUrl()) && p.score()!=null
                && p.score().signum()>=0 && p.score().compareTo(new BigDecimal("30"))<=0)
            .sorted(Comparator.comparingInt(Point::year).reversed()).toList();
        if(selected.isEmpty()) return new Estimate(null,null,"INSUFFICIENT_DATA",List.of(),List.of(),"Chưa có điểm chuẩn các năm trước cùng tổ hợp, phương thức THPT, công thức và thang 30 đã xác minh tương thích.");
        var reference=selected.stream().map(Point::score).reduce(BigDecimal.ZERO,BigDecimal::add)
            .divide(BigDecimal.valueOf(selected.size()),2,java.math.RoundingMode.HALF_UP);
        var difference=score==null?null:PriorityCalculator.round(score.subtract(reference));
        String band=difference==null?"NO_SCORE":difference.compareTo(new BigDecimal("-0.5"))<0?"BELOW":difference.compareTo(new BigDecimal("0.5"))>0?"ABOVE":"NEAR";
        return new Estimate(reference,difference,band,selected,List.of(),"Trung bình cộng "+selected.size()+" năm có dữ liệu tương thích. Sát mốc trong khoảng ±0,5 điểm. Điểm chuẩn có thể thay đổi; cần kiểm tra điều kiện của trường. Không phải xác suất trúng tuyển.");
    }
    public static Estimate forYear(ProgramService.ProgramDto program,int year,String group,BigDecimal score,List<Point> history) {
        program=ThptScoringPlan.normalize(program);
        var rule=ThptScoringPlan.resolve(program);
        if(rule!=null&&!rule.formula().equals(ThptScoringPlan.STANDARD)) return weightedYear(program,rule,year,group,score);
        var d=program.admissionDetails();
        boolean confirmed=ThptComparisonPolicy.calculationSupported(program)&&d!=null&&(d.path("formula").asText().equals("THPT_STANDARD_30")||d.path("calculationSupported").asBoolean(false));
        var matches=history.stream().filter(p->p.year()==year&&p.group().equals(group)).toList();
        Point point=confirmed&&matches.size()==1?matches.getFirst():null;
        if(confirmed&&matches.isEmpty()&&Objects.equals(program.benchmarkYear(),year)
            &&program.subjectGroups().stream().anyMatch(g->g.code().equals(group))&&ThptComparisonPolicy.assess(program).eligible()) {
            point=new Point(group,year,program.benchmark(),d.path("benchmarkSourceUrl").asText(program.sourceUrl()),program.verified()&&d.path("benchmarkVerified").asBoolean(true),true);
        }
        if(confirmed&&matches.isEmpty()&&point==null&&program.subjectGroups().stream().anyMatch(g->g.code().equals(group))) {
            var cutoffs=d.path("workbook").path("cutoffs");
            var candidates=new ArrayList<com.fasterxml.jackson.databind.JsonNode>();
            for(var row:cutoffs) if(row.path("year").asInt()==year&&row.path("method").asText().equals("THPT")) candidates.add(row);
            if(candidates.size()==1) {
                var row=candidates.getFirst();
                if(row.path("scale").asInt()==30&&row.path("score").isNumber())
                    point=new Point(group,year,row.path("score").decimalValue(),null,false,true);
            }
        }
        if(point==null||!point.comparable()||point.score()==null||point.score().signum()<0||point.score().compareTo(new BigDecimal("30"))>0)
            return new Estimate(null,null,"INSUFFICIENT_DATA",List.of(),List.of(year),"Chưa có điểm chuẩn năm "+year+" cùng tổ hợp, phương thức THPT, công thức và thang 30 tương thích.");
        var reference=PriorityCalculator.round(point.score());var difference=score==null?null:PriorityCalculator.round(score.subtract(reference));
        String band=difference==null?"NO_SCORE":difference.compareTo(new BigDecimal("-0.5"))<0?"BELOW":difference.compareTo(BigDecimal.ONE)>=0?"ABOVE":"NEAR";
        return new Estimate(reference,difference,band,List.of(point),List.of(),"Đối chiếu điểm chuẩn "+year+". Dưới mốc hơn 0,5 điểm: cần cân nhắc; từ −0,5 đến dưới +1: gần mốc tham khảo; từ +1 trở lên: có lợi thế về điểm. Cần kiểm tra điều kiện riêng của trường; không phải xác suất trúng tuyển.");
    }
    private static Estimate weightedYear(ProgramService.ProgramDto program,ThptScoringPlan.Rule rule,int year,String group,BigDecimal score) {
        // Legacy history has no formula/scale identity; weighted rules use explicit workbook rows only.
        var matches=new ArrayList<com.fasterxml.jackson.databind.JsonNode>();
        for(var row:program.admissionDetails().path("workbook").path("cutoffs"))
            if(row.path("year").asInt()==year&&row.path("method").asText().equals("THPT"))matches.add(row);
        BigDecimal reference=null;
        if(rule.groups().stream().anyMatch(g->g.code().equals(group))&&matches.size()==1) {
            var row=matches.getFirst();
            if(row.path("scale").asInt()==rule.scale()&&row.path("score").isNumber()
                &&row.path("score").decimalValue().signum()>=0&&row.path("score").decimalValue().compareTo(BigDecimal.valueOf(rule.scale()))<=0)
                reference=PriorityCalculator.round(row.path("score").decimalValue());
        }
        if(reference==null)return new Estimate(null,null,"INSUFFICIENT_DATA",List.of(),List.of(year),"Chưa có mốc đúng năm, công thức và thang điểm tương thích.",rule.scale());
        var difference=score==null?null:PriorityCalculator.round(score.subtract(reference));
        var equivalent=difference==null?null:difference.multiply(new BigDecimal("30")).divide(BigDecimal.valueOf(rule.scale()),12,java.math.RoundingMode.HALF_UP);
        String band=equivalent==null?"NO_SCORE":equivalent.compareTo(new BigDecimal("-0.5"))<0?"BELOW":equivalent.compareTo(BigDecimal.ONE)>=0?"ABOVE":"NEAR";
        var point=new Point(group,year,reference,null,false,true);
        return new Estimate(reference,difference,band,List.of(point),List.of(),"Đối chiếu đúng công thức và thang điểm của chương trình. Không phải xác suất trúng tuyển.",rule.scale());
    }
    private static boolean validSource(String value) {
        try { var u=URI.create(value); return Set.of("https","http").contains(u.getScheme())&&u.getHost()!=null; } catch(Exception e) { return false; }
    }
}
