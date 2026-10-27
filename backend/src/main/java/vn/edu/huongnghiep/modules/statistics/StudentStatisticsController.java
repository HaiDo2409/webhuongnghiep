package vn.edu.huongnghiep.modules.statistics;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/student-statistics")
public class StudentStatisticsController {
    private final StudentStatisticsService stats;
    public StudentStatisticsController(StudentStatisticsService stats){this.stats=stats;}
    @GetMapping("/options") Object options(){return stats.options();}
    @GetMapping({"/overview","/students"}) Object list(jakarta.servlet.http.HttpServletRequest request,
        @RequestParam(defaultValue="") String q,@RequestParam(defaultValue="") String educationLevel,@RequestParam(defaultValue="") String grade,
        @RequestParam(defaultValue="ALL") String type,@RequestParam(defaultValue="LATEST") String mode,
        @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){
        var filter=new StudentStatisticsService.Filter(q,educationLevel,grade,type,from,to,mode);
        return request.getRequestURI().endsWith("/overview")?stats.overview(filter):stats.students(filter,page,size);
    }
    @GetMapping("/students/{id}") Object detail(@PathVariable UUID id,@RequestParam(defaultValue="ALL") String type,
        @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return stats.detail(id,type,from,to,page,size);}
}
