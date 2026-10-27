package vn.edu.huongnghiep.modules.admissions;

import java.math.BigDecimal;
import java.util.*;

/** Explicit three-subject formulas; priority is calculated separately on the resulting scale. */
public class SubjectScoreCalculator {
    public record Score(BigDecimal rawScore,String group,int scale) {
        public Score(BigDecimal rawScore,String group) { this(rawScore,group,30); }
    }
    public Optional<Score> best(Map<String,BigDecimal> scores,ProgramService.ProgramDto program) {
        var rule=ThptScoringPlan.resolve(ThptScoringPlan.normalize(program));
        if(scores==null||rule==null)return Optional.empty();
        return rule.groups().stream().filter(g->g.subjects().stream().allMatch(s->scores.get(s)!=null))
            .map(g->new Score(g.subjects().stream().map(s->scores.get(s).multiply(s.equals(rule.weightedSubject())?new BigDecimal("2"):BigDecimal.ONE))
                .reduce(BigDecimal.ZERO,BigDecimal::add).multiply(rule.multiplier()),g.code(),rule.scale()))
            .max(Comparator.comparing(Score::rawScore));
    }
    public Optional<Score> best(Map<String,BigDecimal> scores,List<ProgramService.SubjectGroup> groups) {
        if(scores==null) return Optional.empty();
        return groups.stream().filter(g->g.subjects().stream().allMatch(s->scores.get(s)!=null))
            .map(g->new Score(g.subjects().stream().map(scores::get).reduce(BigDecimal.ZERO,BigDecimal::add),g.code()))
            .max(Comparator.comparing(Score::rawScore));
    }
}
