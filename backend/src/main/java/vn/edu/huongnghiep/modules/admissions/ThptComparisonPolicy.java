package vn.edu.huongnghiep.modules.admissions;

import java.math.BigDecimal;

/** A score below 30 alone does not establish formula compatibility. */
public final class ThptComparisonPolicy {
    private ThptComparisonPolicy() {}
    public record Decision(boolean eligible,String note) {}
    public static boolean calculationSupported(ProgramService.ProgramDto p) {
        return ThptScoringPlan.resolve(ThptScoringPlan.normalize(p))!=null;
    }
    public static Decision assess(ProgramService.ProgramDto p) {
        p=ThptScoringPlan.normalize(p);
        if(!calculationSupported(p))return new Decision(false,"Trường dùng cách tính riêng – xem đề án tuyển sinh. Chưa so sánh với tổng ba môn không hệ số.");
        var d=p.admissionDetails();
        boolean explicit=d!=null&&(d.hasNonNull("formula")||d.path("calculationSupported").asBoolean(false));
        if(!explicit)return new Decision(false,"Chưa xác nhận công thức và thang điểm của chương trình; chưa tính chênh lệch với điểm chuẩn.");
        if(p.benchmark()==null||p.benchmarkYear()==null||p.benchmark().compareTo(BigDecimal.ZERO)<0||p.benchmark().compareTo(BigDecimal.valueOf(ThptScoringPlan.resolve(p).scale()))>0)return new Decision(false,"Chưa có điểm chuẩn cùng thang điểm để đối chiếu.");
        return new Decision(true,"Đối chiếu theo công thức chương trình và ưu tiên với dữ liệu điểm chuẩn đã nhập; còn cần kiểm tra điều kiện phụ của trường.");
    }
}
