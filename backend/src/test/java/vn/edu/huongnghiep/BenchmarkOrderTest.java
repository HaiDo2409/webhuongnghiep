package vn.edu.huongnghiep;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import vn.edu.huongnghiep.modules.admissions.BenchmarkOrder;
import static vn.edu.huongnghiep.modules.admissions.BenchmarkOrder.Preference.*;
class BenchmarkOrderTest {
    List<String> sorted(BenchmarkOrder.Preference preference){return Arrays.asList("-2","1","-0.5","0.5","0","0.3","2","-0.1","-1",null).stream().sorted(BenchmarkOrder.comparator(s->s==null?null:new BigDecimal(s),preference)).toList();}
    @Test void suitableSortsAbsoluteDifferenceWithoutFavoringEitherSign(){assertThat(sorted(NEAR)).containsExactly("0","-0.1","0.3","-0.5","0.5","1","-1","-2","2",null);}
    @Test void highToLowOrdersByCutoffInsteadOfDifference(){assertThat(sorted(ABOVE)).containsExactly("-2","-1","-0.5","-0.1","0","0.3","0.5","1","2",null);}
    @Test void lowToHighOrdersByCutoffInsteadOfDifference(){assertThat(sorted(BELOW)).containsExactly("2","1","0.5","0.3","0","-0.1","-0.5","-1","-2",null);}
    @Test void noPreferredMatchNeverRemovesItemsAndHighScoreUsesNearestLowerCutoff(){
        var cutoffs=List.of(new BigDecimal("52"),new BigDecimal("129"),new BigDecimal("120"));
        for(var preference:List.of(NEAR,ABOVE))assertThat(cutoffs.stream().sorted(BenchmarkOrder.comparator(c->new BigDecimal("134").subtract(c),preference)).toList()).containsExactly(new BigDecimal("129"),new BigDecimal("120"),new BigDecimal("52"));
        assertThat(cutoffs.stream().sorted(BenchmarkOrder.comparator(c->new BigDecimal("134").subtract(c),BELOW)).toList()).containsExactly(new BigDecimal("52"),new BigDecimal("120"),new BigDecimal("129"));
    }
    @Test void suitableUsesDisplayedAbsoluteGapWhileCutoffSortUsesItsOwnKey(){
        record Score(String id,BigDecimal difference,BigDecimal cutoff){}
        var values=List.of(new Score("A",new BigDecimal("0.1"),new BigDecimal("25")),new Score("B",new BigDecimal("10"),new BigDecimal("27")),new Score("C",new BigDecimal("-0.5"),new BigDecimal("26")));
        assertThat(values.stream().sorted(BenchmarkOrder.comparator(Score::difference,Score::cutoff,NEAR)).map(Score::id)).containsExactly("A","C","B");
        assertThat(values.stream().sorted(BenchmarkOrder.comparator(Score::difference,Score::cutoff,ABOVE)).map(Score::id)).containsExactly("B","C","A");
        assertThat(values.stream().sorted(BenchmarkOrder.comparator(Score::difference,Score::cutoff,BELOW)).map(Score::id)).containsExactly("A","C","B");
    }
}
