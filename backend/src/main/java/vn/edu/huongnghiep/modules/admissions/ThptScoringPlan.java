package vn.edu.huongnghiep.modules.admissions;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.*;

/** Explicit rules from the supplied workbook. Incomplete expressions are never evaluated. */
public final class ThptScoringPlan {
    private ThptScoringPlan() {}
    public static final String STANDARD="THPT_STANDARD_30", MATH_NORMALIZED="THPT_MATH_2_NORMALIZED_30",
        LITERATURE_NORMALIZED="THPT_LITERATURE_2_NORMALIZED_30", LITERATURE_40="THPT_LITERATURE_2_40";
    public record Rule(String formula,int scale,String weightedSubject,BigDecimal multiplier,List<ProgramService.SubjectGroup> groups) {}
    private static final List<ProgramService.SubjectGroup> D01=List.of(new ProgramService.SubjectGroup("D01",List.of("toan","van","anh")));
    private static Rule rule(String formula,List<ProgramService.SubjectGroup> groups) {
        return switch(formula) {
            case STANDARD -> new Rule(formula,30,null,BigDecimal.ONE,groups==null?List.of():groups);
            case MATH_NORMALIZED -> new Rule(formula,30,"toan",new BigDecimal("0.75"),D01);
            case LITERATURE_NORMALIZED -> new Rule(formula,30,"van",new BigDecimal("0.75"),D01);
            case LITERATURE_40 -> new Rule(formula,40,"van",BigDecimal.ONE,D01);
            default -> null;
        };
    }
    public static Rule resolve(ProgramService.ProgramDto p) {
        var d=p.admissionDetails();
        String formula=d==null?STANDARD:d.path("formula").asText(STANDARD);
        var result=rule(formula,p.subjectGroups());
        if(result==null || d!=null&&(d.has("calculationSupported")&&!d.path("calculationSupported").asBoolean()
            ||d.hasNonNull("method")&&!d.path("method").asText().equals("THPT")
            ||d.hasNonNull("scale")&&d.path("scale").asInt()!=result.scale())) return null;
        return result;
    }
    public static ProgramService.ProgramDto normalize(ProgramService.ProgramDto p) {
        var d=p.admissionDetails();
        if(!(d instanceof ObjectNode)||!d.path("workbook").isObject()||d.path("calculationSupported").asBoolean(false)&&p.subjectGroups()!=null&&!p.subjectGroups().isEmpty()) return p;
        if(d.hasNonNull("method")&&!d.path("method").asText().equals("THPT")
            ||d.hasNonNull("formula")&&rule(d.path("formula").asText(),p.subjectGroups())==null
            ||d.path("workbook").hasNonNull("major")&&!d.path("workbook").path("major").asText().equals(p.major()))return p;
        String text=Normalizer.normalize(d.path("workbook").path("formula").asText(),Normalizer.Form.NFC).toLowerCase(Locale.ROOT).replaceAll("\\s+","");
        Rule r=switch(text) {
            case "d01","toán+văn+tiếnganh" -> rule(STANDARD,D01);
            case "văn+sử+tiếnganh" -> rule(STANDARD,List.of(new ProgramService.SubjectGroup("D14",List.of("van","su","anh"))));
            case "(toánx2+văn+tiếnganh)x3/4" -> rule(MATH_NORMALIZED,D01);
            case "(vănx2+toán+tiếnganh)x3/4" -> rule(LITERATURE_NORMALIZED,D01);
            case "vănx2+toán+tiếnganh" -> rule(LITERATURE_40,D01);
            default -> null;
        };
        if(r==null)return p;
        if(d.hasNonNull("scale")&&d.path("scale").asInt()!=r.scale()
            ||p.subjectGroups()!=null&&!p.subjectGroups().isEmpty()&&!p.subjectGroups().equals(r.groups()))return p;
        ObjectNode copy=((ObjectNode)d).deepCopy();
        copy.put("formula",r.formula()).put("method","THPT").put("scale",r.scale()).put("calculationSupported",true);
        var workbook=(ObjectNode)copy.path("workbook");workbook.put("calculationSupported",true);
        // A current formula establishes the current scale, never the scale of older years.
        for(var cutoff:workbook.path("cutoffs")) if(cutoff instanceof ObjectNode row&&row.path("year").asInt()==p.admissionYear()
            &&row.path("method").asText().equals("THPT")&&!row.hasNonNull("scale")&&row.path("score").isNumber()
            &&row.path("score").decimalValue().signum()>=0&&row.path("score").decimalValue().compareTo(BigDecimal.valueOf(r.scale()))<=0) row.put("scale",r.scale());
        return new ProgramService.ProgramDto(p.id(),p.school(),p.shortName(),p.major(),p.majorCode(),p.admissionYear(),r.groups(),p.hollandProfile(),p.benchmark(),p.benchmarkYear(),p.sourceUrl(),p.verified(),p.published(),p.revision(),copy,p.majorId(),p.schoolId());
    }
}
