package vn.edu.huongnghiep;
import java.math.BigDecimal;import java.util.*;import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;import vn.edu.huongnghiep.modules.admissions.rules.ScoreExpression;import vn.edu.huongnghiep.shared.ApiException;
class ScoreExpressionTest {
 private BigDecimal calculate(String expression){return ScoreExpression.evaluate(expression,Map.of("hsa",new BigDecimal("125"),"toan",new BigDecimal("9")));}
 @Test void arithmeticUsesPrecedenceAndParentheses(){assertEquals(0,new BigDecimal("28.5").compareTo(calculate("27 + (hsa - 100) * 3 / 50")));assertEquals(0,new BigDecimal("38").compareTo(calculate("(27+(hsa-100)*3/50)*4/3")));}
 @Test void boundsAndRoundingAreExplicit(){assertEquals(new BigDecimal("30.00"),calculate("round(min(30,max(0,toan*4)),2)"));assertEquals(new BigDecimal("0.67"),calculate("round(2/3,2)"));}
 @Test void missingVariablesAreNeverZero(){assertThrows(ApiException.class,()->calculate("missing+1"));var n=ScoreExpression.compile("toan+1",Set.of("toan"));assertThrows(ApiException.class,()->n.value(Map.of()));}
 @Test void scriptsAndInvalidSyntaxAreRejected(){for(String s:List.of("Runtime.getRuntime()","1;2","toan[0]","eval(2)","1e2","1..2","min(1)","1 2",""))assertThrows(ApiException.class,()->calculate(s),s);}
 @Test void divisionByZeroAndHugeValuesAreRejected(){assertThrows(ApiException.class,()->calculate("1/(hsa-125)"));assertThrows(ApiException.class,()->calculate("999999999999*999999999999"));assertThrows(ApiException.class,()->calculate("round(2,1000)"));}
 @Test void expressionComplexityIsLimited(){assertThrows(ApiException.class,()->calculate("(".repeat(41)+"1"+")".repeat(41)));}
}
