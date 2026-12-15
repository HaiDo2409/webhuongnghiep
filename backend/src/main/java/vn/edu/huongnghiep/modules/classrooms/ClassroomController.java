package vn.edu.huongnghiep.modules.classrooms;
import java.util.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;

@RestController
public class ClassroomController {
    private final ClassroomService service;
    public ClassroomController(ClassroomService service){this.service=service;}
    public record NewClass(@NotBlank @Size(max=100) String name,@NotBlank @Size(max=30) String academicYear){}
    public record Assignment(@NotNull UUID teacherId,boolean assigned){}
    public record Review(@NotNull @Pattern(regexp="APPROVED|REJECTED") String status){}
    public record Join(@NotBlank @Size(max=32) String code){}
    public record Active(boolean active){}
    @GetMapping("/api/teacher/classes") Object classes(){return service.classes();}
    @PostMapping("/api/admin/classes") Object create(@Valid @RequestBody NewClass r){return Map.of("id",service.create(r.name(),r.academicYear()));}
    @PutMapping("/api/admin/classes/{id}/teachers") void assign(@PathVariable UUID id,@Valid @RequestBody Assignment r){service.assign(id,r.teacherId(),r.assigned());}
    @PutMapping("/api/admin/classes/{id}/active") void active(@PathVariable UUID id,@RequestBody Active r){service.active(id,r.active());}
    @PostMapping("/api/admin/classes/{id}/rotate-code") void rotate(@PathVariable UUID id){service.rotate(id);}
    @GetMapping("/api/teacher/classes/{id}/teachers") Object teachers(@PathVariable UUID id){return service.teachers(id);}
    @GetMapping("/api/teacher/classes/{id}/members") Object members(@PathVariable UUID id,@RequestParam(defaultValue="0") int page){return service.members(id,page);}
    @PutMapping("/api/teacher/classes/{id}/members/{student}") void review(@PathVariable UUID id,@PathVariable UUID student,@Valid @RequestBody Review r){service.review(id,student,r.status());}
    @GetMapping("/api/teacher/classes/{id}/overview") Object overview(@PathVariable UUID id){return service.overview(id);}
    @GetMapping("/api/teacher/classes/{id}/students/{student}/results") Object results(@PathVariable UUID id,@PathVariable UUID student,@RequestParam(defaultValue="0") int page){return service.results(id,student,page);}
    @GetMapping("/api/me/classes") Object mine(){return service.myClasses();}
    @PostMapping("/api/me/classes/join") void join(@Valid @RequestBody Join r){service.join(r.code());}
}
