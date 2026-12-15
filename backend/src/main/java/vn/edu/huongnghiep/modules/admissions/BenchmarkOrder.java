package vn.edu.huongnghiep.modules.admissions;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.function.Function;

/** Sorting changes order, never membership. Missing sort keys are always last. */
public final class BenchmarkOrder {
    private BenchmarkOrder(){}
    // Retain the API keys: ABOVE = cutoff high-to-low, BELOW = cutoff low-to-high, NEAR = absolute gap.
    public enum Preference { ABOVE, NEAR, BELOW }
    public static Preference band(BigDecimal x){return x.abs().compareTo(new BigDecimal("0.5"))<=0?Preference.NEAR:x.signum()>0?Preference.ABOVE:Preference.BELOW;}
    /** Convenience for one input score: the cutoff order is inverse to the difference order. */
    public static <T> Comparator<T> comparator(Function<T,BigDecimal> difference,Preference preference){
        return comparator(difference,value->{var x=difference.apply(value);return x==null?null:x.negate();},preference);
    }
    public static <T> Comparator<T> comparator(Function<T,BigDecimal> difference,Function<T,BigDecimal> cutoff,Preference preference){
        Preference selected=preference==null?Preference.NEAR:preference;
        return switch(selected){
            case ABOVE -> Comparator.comparing(cutoff,Comparator.nullsLast(Comparator.reverseOrder()));
            case BELOW -> Comparator.comparing(cutoff,Comparator.nullsLast(Comparator.naturalOrder()));
            case NEAR -> Comparator.comparing(value->{var x=difference.apply(value);return x==null?null:x.abs();},Comparator.nullsLast(Comparator.naturalOrder()));
        };
    }
}
