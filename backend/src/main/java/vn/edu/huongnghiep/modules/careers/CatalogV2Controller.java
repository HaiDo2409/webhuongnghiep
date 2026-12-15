package vn.edu.huongnghiep.modules.careers;
import java.io.IOException;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
@RestController
@RequestMapping("/api/admin/catalog-imports")
public class CatalogV2Controller {
    private final CatalogV2Service service;
    public CatalogV2Controller(CatalogV2Service service){this.service=service;}
    @GetMapping("/rules") public ResponseEntity<byte[]> rules()throws IOException{return download(service.rules(),"Quy_tac_nhap_Excel_v2.xlsx");}
    @GetMapping("/template") public ResponseEntity<byte[]> template()throws IOException{return download(service.export(true),"Ban_do_huong_nghiep_mau_v2.xlsx");}
    @GetMapping("/export") public ResponseEntity<byte[]> export()throws IOException{return download(service.export(false),"Ban_do_huong_nghiep_du_lieu_v2.xlsx");}
    private ResponseEntity<byte[]> download(byte[] data,String name){return ResponseEntity.ok().header("Content-Disposition","attachment; filename="+name).contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")).body(data);}
    @PostMapping("/preview") public Object preview(@RequestParam MultipartFile file)throws IOException{return service.preview(file.getBytes(),file.getOriginalFilename()==null?"upload.xlsx":file.getOriginalFilename());}
    @GetMapping public Object history(){return service.history();}
    @PostMapping("/{id}/commit") public Object commit(@PathVariable UUID id){return service.commit(id);}
    @PostMapping("/{id}/revert") public Object revert(@PathVariable UUID id){return service.revert(id);}
}
