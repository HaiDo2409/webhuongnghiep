package vn.edu.huongnghiep.modules.documents;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
@RestController
public class DocumentController {
 private final DocumentService docs;public DocumentController(DocumentService docs){this.docs=docs;}
 @PostMapping("/api/admin/documents") public Object upload(@RequestParam MultipartFile file)throws java.io.IOException{return docs.upload(file);}
 @DeleteMapping("/api/admin/documents/{id}") public void remove(@PathVariable UUID id){docs.removeStaged(id);}
 @GetMapping("/api/documents/{id}") public ResponseEntity<ByteArrayResource> read(@PathVariable UUID id,@RequestParam(defaultValue="false") boolean download){var file=docs.file(id);var disposition=(download?ContentDisposition.attachment():ContentDisposition.inline()).filename(file.name(),StandardCharsets.UTF_8).build();return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).contentLength(file.bytes().length).header(HttpHeaders.CONTENT_DISPOSITION,disposition.toString()).header(HttpHeaders.CACHE_CONTROL,"no-store").header("X-Content-Type-Options","nosniff").header("Content-Security-Policy","frame-ancestors 'self'").body(new ByteArrayResource(file.bytes()));}
}
