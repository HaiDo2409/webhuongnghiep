package vn.edu.huongnghiep.modules.admissions;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
@RestController
public class ExamRecommendationController {
    private final ExamRecommendationService service;
    public ExamRecommendationController(ExamRecommendationService service){this.service=service;}
    @PostMapping("/api/admissions/exam-recommendations")
    public Object recommend(@Valid @RequestBody ExamRecommendationService.Request request,HttpSession session){return service.recommend(request,session);}
}
