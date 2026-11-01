package vn.edu.huongnghiep.modules.admissions.rules;
import java.math.*;
import java.util.*;
import vn.edu.huongnghiep.shared.ApiException;
/** Restricted arithmetic language. No scripts, reflection, property access or external calls. */
public final class ScoreExpression {
 private static final MathContext MC=new MathContext(20,RoundingMode.HALF_UP);
 public interface Node { BigDecimal value(Map<String,BigDecimal> variables); }
 private final String text;private final Set<String> variables;private int cursor,depth,nodes;
 private ScoreExpression(String text,Set<String> variables){this.text=text;this.variables=variables;}
 public static Node compile(String text,Set<String> variables){
  if(text==null||text.isBlank()||text.length()>2000)throw ApiException.invalid("Công thức cần từ 1 đến 2000 ký tự.");
  var parser=new ScoreExpression(text,variables);Node result=parser.expression();parser.space();if(parser.cursor!=text.length())throw parser.error();return result;
 }
 public static BigDecimal evaluate(String text,Map<String,BigDecimal> variables){return compile(text,variables.keySet()).value(variables);}
 private ApiException error(){return ApiException.invalid("Công thức không hợp lệ gần vị trí "+(cursor+1)+". Dùng biến đã khai báo, + - * /, ngoặc, min/max hoặc round(điểm, số chữ số).");}
 private void space(){while(cursor<text.length()&&Character.isWhitespace(text.charAt(cursor)))cursor++;}
 private boolean take(char c){space();if(cursor<text.length()&&text.charAt(cursor)==c){cursor++;return true;}return false;}
 private Node expression(){Node n=term();while(true){if(take('+')){Node l=n,r=term();n=v->bounded(l.value(v).add(r.value(v),MC));}else if(take('-')){Node l=n,r=term();n=v->bounded(l.value(v).subtract(r.value(v),MC));}else return n;}}
 private Node term(){Node n=factor();while(true){if(take('*')){Node l=n,r=factor();n=v->bounded(l.value(v).multiply(r.value(v),MC));}else if(take('/')){Node l=n,r=factor();n=v->{var d=r.value(v);if(d.signum()==0)throw ApiException.invalid("Công thức chia cho 0 với bộ điểm này.");return bounded(l.value(v).divide(d,MC));};}else return n;}}
 private Node factor(){
  if(++depth>40||++nodes>500)throw ApiException.invalid("Công thức quá phức tạp.");
  try{
   if(take('+'))return factor();if(take('-')){Node n=factor();return v->n.value(v).negate();}
   if(take('(')){Node n=expression();if(!take(')'))throw error();return n;}
   space();int start=cursor;
   while(cursor<text.length()&&(Character.isDigit(text.charAt(cursor))||text.charAt(cursor)=='.'))cursor++;
   if(cursor>start){try{var value=bounded(new BigDecimal(text.substring(start,cursor),MC));return v->value;}catch(NumberFormatException e){throw error();}}
   while(cursor<text.length()&&(text.charAt(cursor)>='a'&&text.charAt(cursor)<='z'||text.charAt(cursor)>='A'&&text.charAt(cursor)<='Z'||text.charAt(cursor)=='_'||cursor>start&&Character.isDigit(text.charAt(cursor))))cursor++;
   if(start==cursor)throw error();String name=text.substring(start,cursor);
   if(take('(')){
    if(!Set.of("min","max","round").contains(name))throw error();Node a=expression();if(!take(','))throw error();Node b=expression();if(!take(')'))throw error();
    return v->{var x=a.value(v);var y=b.value(v);if(name.equals("min"))return x.min(y);if(name.equals("max"))return x.max(y);try{int scale=y.intValueExact();if(scale<0||scale>6)throw error();return x.setScale(scale,RoundingMode.HALF_UP);}catch(ArithmeticException e){throw error();}};
   }
   if(!variables.contains(name))throw ApiException.invalid("Biến chưa khai báo: "+name);
   return v->{var x=v.get(name);if(x==null)throw ApiException.invalid("Thiếu điểm: "+name);return bounded(x);};
  }finally{depth--;}
 }
 private static BigDecimal bounded(BigDecimal n){if(n==null||n.abs().compareTo(new BigDecimal("1000000000000"))>0)throw ApiException.invalid("Giá trị tính toán vượt giới hạn.");return n;}
}
