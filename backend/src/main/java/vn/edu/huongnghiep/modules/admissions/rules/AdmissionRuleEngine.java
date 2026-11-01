package vn.edu.huongnghiep.modules.admissions.rules;
import java.math.*;import java.net.URI;import java.util.*;
import vn.edu.huongnghiep.shared.ApiException;
public final class AdmissionRuleEngine {
 public record Field(String key,String label,BigDecimal min,BigDecimal max){}
 public record Case(String name,Map<String,BigDecimal> values,BigDecimal expected){}
 public record Definition(UUID schoolId,String method,int year,String name,String scope,String sourceUrl,String notes,BigDecimal scale,int precision,List<Field> fields,String formula,List<Case> testCases){}
 public record Result(BigDecimal score,BigDecimal scale,String formula,Map<String,BigDecimal> values){}
 public static void validate(Definition d){
  if(d==null||d.schoolId()==null||!Set.of("THPT","APTITUDE","THINKING").contains(Objects.toString(d.method(),""))||d.year()<2000||d.year()>2100)throw ApiException.invalid("Chọn trường, phương thức và năm hợp lệ.");
  text(d.name(),200,true,"Tên cấu hình");text(d.scope(),2000,true,"Phạm vi ngành/nhóm chương trình");text(d.notes(),5000,false,"Điều kiện và lưu ý");text(d.sourceUrl(),2000,true,"Nguồn quy định");
  try{var u=URI.create(d.sourceUrl());if(!Set.of("http","https").contains(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null)throw new IllegalArgumentException();}catch(IllegalArgumentException e){throw ApiException.invalid("Nguồn quy định cần URL HTTP/HTTPS đầy đủ.");}
  if(d.scale()==null||d.scale().signum()<=0||d.scale().compareTo(new BigDecimal("10000"))>0||d.precision()<0||d.precision()>4)throw ApiException.invalid("Thang điểm cần lớn hơn 0, tối đa 10000; làm tròn từ 0 đến 4 chữ số.");
  if(d.fields()==null||d.fields().isEmpty()||d.fields().size()>20)throw ApiException.invalid("Khai báo từ 1 đến 20 ô nhập điểm.");
  var keys=new HashSet<String>();for(var f:d.fields()){
   if(f==null||f.key()==null||!f.key().matches("[a-z][a-z0-9_]{0,29}")||!keys.add(f.key())||Set.of("min","max","round").contains(f.key()))throw ApiException.invalid("Tên biến phải duy nhất, bắt đầu bằng chữ thường, chỉ gồm chữ không dấu, số và dấu _.");
   text(f.label(),120,true,"Tên ô điểm");if(f.min()==null||f.max()==null||f.min().compareTo(f.max())>=0||f.min().abs().compareTo(new BigDecimal("1000000"))>0||f.max().abs().compareTo(new BigDecimal("1000000"))>0)throw ApiException.invalid("Khoảng nhập điểm không hợp lệ.");
  }
  ScoreExpression.compile(d.formula(),keys);if(d.testCases()!=null&&d.testCases().size()>20)throw ApiException.invalid("Tối đa 20 bộ điểm thử.");
 }
 private static void text(String s,int max,boolean required,String label){if(s==null?required:s.length()>max||required&&s.isBlank())throw ApiException.invalid(label+" không hợp lệ; tối đa "+max+" ký tự.");}
 public static Result calculate(Definition d,Map<String,BigDecimal> values){
  validate(d);if(values==null||values.size()!=d.fields().size())throw ApiException.invalid("Nhập đủ các ô điểm của cấu hình đã chọn.");
  for(var f:d.fields()){var v=values.get(f.key());if(v==null||v.compareTo(f.min())<0||v.compareTo(f.max())>0||v.precision()>20||v.scale()>8)throw ApiException.invalid(f.label()+" cần trong khoảng "+f.min()+"–"+f.max()+" và tối đa 8 chữ số thập phân.");}
  var score=ScoreExpression.evaluate(d.formula(),values);if(score.signum()<0||score.compareTo(d.scale())>0)throw ApiException.invalid("Công thức trả điểm ngoài thang đã khai báo. Admin cần kiểm tra lại công thức hoặc khoảng điểm.");
  return new Result(score.setScale(d.precision(),RoundingMode.HALF_UP),d.scale(),d.formula(),Map.copyOf(values));
 }
 public static List<Result> test(Definition d){validate(d);if(d.testCases()==null||d.testCases().isEmpty())throw ApiException.invalid("Thêm ít nhất một bộ điểm thử kèm kết quả mong đợi trước khi công khai.");var results=new ArrayList<Result>();
  for(var c:d.testCases()){if(c==null||c.expected()==null||c.expected().signum()<0||c.expected().compareTo(d.scale())>0)throw ApiException.invalid("Điểm mong đợi không hợp lệ.");text(c.name(),120,true,"Tên bộ thử");var result=calculate(d,c.values());if(result.score().compareTo(c.expected().setScale(d.precision(),RoundingMode.HALF_UP))!=0)throw ApiException.invalid("Bộ thử "+c.name()+": kết quả "+result.score()+" khác mong đợi "+c.expected()+".");results.add(result);}return results;
 }
}
