package vn.edu.huongnghiep.modules.news;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
public class NewsController {
    private final NewsService news;
    public NewsController(NewsService news){this.news=news;}
    @GetMapping({"/api/news","/api/admin/news"}) Object list(jakarta.servlet.http.HttpServletRequest request,
        @RequestParam(defaultValue="") String q,@RequestParam(defaultValue="") String category,@RequestParam(defaultValue="") String kind,
        @RequestParam(required=false) UUID schoolId,@RequestParam(required=false) Integer year,@RequestParam(defaultValue="") String status,
        @RequestParam(required=false) UUID tagId,@RequestParam(required=false) UUID programId,@RequestParam(required=false) String careerId,
        @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="9") int size){return news.list(request.getRequestURI().startsWith("/api/admin/"),q,category,kind,schoolId,year,status,tagId,programId,careerId,page,size);}
    @GetMapping("/api/news/highlights") Object highlights(){return news.highlights();}
    @GetMapping("/api/news/options") Object options(){return news.options(false);}
    @GetMapping("/api/admin/news/options") Object adminOptions(){return news.options(true);}
    @GetMapping("/api/news/{id}") Object detail(@PathVariable UUID id){return news.detail(id,false);}
    @GetMapping("/api/admin/news/{id}") Object adminDetail(@PathVariable UUID id){return news.detail(id,true);}
    @PostMapping("/api/admin/news") Object create(@RequestBody NewsService.Input input){return news.save(null,input);}
    @PutMapping("/api/admin/news/{id}") Object update(@PathVariable UUID id,@RequestBody NewsService.Input input){return news.save(id,input);}
    @DeleteMapping("/api/admin/news/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) void delete(@PathVariable UUID id,@RequestParam long revision){news.delete(id,revision);}
}
