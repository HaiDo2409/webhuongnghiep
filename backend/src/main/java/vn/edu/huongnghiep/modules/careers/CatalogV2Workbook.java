package vn.edu.huongnghiep.modules.careers;

import java.io.*;
import java.util.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.openxml4j.util.ZipSecureFile;
import vn.edu.huongnghiep.shared.ApiException;

/** V2 is deliberately separate from the legacy THPT-only workbook contract. */
public final class CatalogV2Workbook {
    private CatalogV2Workbook() {}
    public static final String VERSION="STEM_COMPASS_CATALOG_V2";
    public static final Map<String,List<String>> HEADERS=new LinkedHashMap<>();
    static {
        HEADERS.put("TRUONG",List.of("ma_truong","ten_truong","website","cong_khai","nguon_de_an","nam_de_an","da_xac_minh_de_an","revision"));
        HEADERS.put("NGANH_DAO_TAO",List.of("ma_lien_ket","ten_nganh","ma_nganh_chinh_thuc","nguon","nam_du_lieu","da_xac_minh"));
        HEADERS.put("NGHE_NGHIEP",List.of("ma_nghe","ten_tieng_viet","ten_tieng_anh","holland","mo_ta","nhom_nganh","nganh_tham_khao","ky_nang","nhom_stem","luong_thap_vnd","luong_cao_vnd","ky_luong","khu_vuc_luong","nam_luong","nguon_luong","trien_vong","khu_vuc_trien_vong","nam_trien_vong","nguon_trien_vong","nguon","nam_du_lieu","cong_khai","du_lieu_bo_sung","revision"));
        HEADERS.put("CHUONG_TRINH",List.of("ma_lien_ket","ma_truong","ma_lien_ket_nganh","ten_chuong_trinh","ma_nganh","nam_tuyen_sinh","to_hop","cong_thuc","thang_diem","nguon","da_xac_minh","cong_khai","du_lieu_bo_sung","ho_so_holland","revision"));
        HEADERS.put("DIEM_CHUAN",List.of("ma_chuong_trinh","vi_tri","nam","phuong_thuc","to_hop","thang_diem","diem","nguon","da_xac_minh","co_the_so_sanh","du_lieu_bo_sung"));
        HEADERS.put("TAG",List.of("ma_tag","ten_tag","hoat_dong","revision"));
        HEADERS.put("TAG_NGHE",List.of("ma_nghe","ma_tag","thao_tac","revision"));
        HEADERS.put("TAG_CHUONG_TRINH",List.of("ma_chuong_trinh","ma_tag","thao_tac","revision"));
        HEADERS.put("LOAI_TRU_GOI_Y",List.of("ma_nghe","ma_chuong_trinh","thao_tac","revision"));
    }
    public static final class TableRow {
        private final int row;private final Map<String,String> cells;private String column="Dữ liệu";
        public TableRow(int row,Map<String,String> cells){this.row=row;this.cells=cells;}
        public int row(){return row;}public Map<String,String> cells(){return cells;}public String column(){return column;}
        public String get(String name){column=name;return cells.getOrDefault(name,"");}
    }
    public static Map<String,List<TableRow>> read(byte[] bytes) {
        if(bytes.length==0||bytes.length>10*1024*1024)throw ApiException.invalid("File .xlsx cần không rỗng và tối đa 10 MB.");
        ZipSecureFile.setMaxEntrySize(64*1024*1024);ZipSecureFile.setMaxTextSize(64*1024*1024);
        try(var wb=new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            if(wb.isMacroEnabled()||!wb.getExternalLinksTable().isEmpty())throw ApiException.invalid("Không nhận macro hoặc liên kết workbook bên ngoài.");
            if(wb.getNumberOfSheets()>16)throw ApiException.invalid("Tối đa 16 sheet.");
            var guide=wb.getSheet("HUONG_DAN");
            if(guide==null||guide.getRow(1)==null||guide.getRow(1).getCell(1)==null||!VERSION.equals(guide.getRow(1).getCell(1).getStringCellValue()))throw ApiException.invalid("Hãy dùng mẫu Excel hợp nhất v2; file cũ dùng phần Nhập mẫu cũ.");
            Map<String,List<TableRow>> result=new LinkedHashMap<>();DataFormatter f=new DataFormatter(Locale.ROOT);
            int cells=0;
            for(Sheet sh:wb) {
                if(!CatalogV2Guide.SHEETS.contains(sh.getSheetName())&&!HEADERS.containsKey(sh.getSheetName()))throw ApiException.invalid("Sheet không được hỗ trợ: "+sh.getSheetName());
                if(sh.getLastRowNum()>20000)throw ApiException.invalid(sh.getSheetName()+": tối đa 20.000 dòng.");
                for(Row row:sh)for(Cell c:row){if(++cells>1000000)throw ApiException.invalid("File có quá nhiều ô.");if(c.getCellType()==CellType.FORMULA||c.getCellType()==CellType.ERROR)throw ApiException.invalid(sh.getSheetName()+" dòng "+(row.getRowNum()+1)+": chỉ nhận giá trị, không nhận công thức Excel/ô lỗi.");}
                if(CatalogV2Guide.SHEETS.contains(sh.getSheetName()))continue;
                if(sh.getRow(0)==null)throw ApiException.invalid(sh.getSheetName()+": thiếu tiêu đề.");
                Map<String,Integer> headers=new LinkedHashMap<>();
                for(Cell c:sh.getRow(0)) {String h=f.formatCellValue(c).strip();if(!HEADERS.get(sh.getSheetName()).contains(h)||headers.putIfAbsent(h,c.getColumnIndex())!=null)throw ApiException.invalid(sh.getSheetName()+": tiêu đề sai hoặc trùng: "+h);}
                if(!headers.containsKey(HEADERS.get(sh.getSheetName()).getFirst()))throw ApiException.invalid(sh.getSheetName()+": thiếu cột mã liên kết.");
                List<TableRow> rows=new ArrayList<>();
                for(int n=1;n<=sh.getLastRowNum();n++){Row row=sh.getRow(n);if(row==null)continue;Map<String,String> values=new LinkedHashMap<>();for(var h:headers.entrySet())values.put(h.getKey(),f.formatCellValue(row.getCell(h.getValue())).strip());if(values.values().stream().anyMatch(v->!v.isBlank()))rows.add(new TableRow(n+1,values));}
                result.put(sh.getSheetName(),rows);
            }
            if(result.values().stream().allMatch(List::isEmpty))throw ApiException.invalid("File chưa có dữ liệu.");
            return result;
        }catch(ApiException e){throw e;}catch(Exception e){throw ApiException.invalid("Không đọc được file .xlsx v2. Kiểm tra định dạng, mã hóa hoặc giới hạn file.");}
    }
    public static XSSFWorkbook create() {
        var wb=new XSSFWorkbook();CatalogV2Guide.add(wb);
        for(var e:HEADERS.entrySet()){var sh=wb.createSheet(e.getKey());var r=sh.createRow(0);for(int i=0;i<e.getValue().size();i++){String h=e.getValue().get(i);r.createCell(i).setCellValue(h);sh.setColumnWidth(i,Math.min(45,Math.max(20,h.length()+2))*256);if(h.equals("du_lieu_bo_sung")||h.equals("ho_so_holland"))sh.setColumnHidden(i,true);}sh.createFreezePane(0,1);}
        return wb;
    }
    public static void append(Workbook wb,String sheet,Map<String,?> values) {
        var sh=wb.getSheet(sheet);var r=sh.createRow(sh.getLastRowNum()+1);int i=0;
        for(String h:HEADERS.get(sheet)){Object v=values.get(h);var c=r.createCell(i++);if(v!=null){String text=v.toString();if(text.length()>32767)throw ApiException.invalid("Nội dung vượt giới hạn ô Excel: "+sheet+" / "+h);c.setCellValue(text);}}
    }
}
