package vn.edu.huongnghiep;

import java.io.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import vn.edu.huongnghiep.modules.careers.CatalogV2Workbook;
import vn.edu.huongnghiep.shared.ApiException;
import static org.assertj.core.api.Assertions.*;

class CatalogV2GuideTest {
    @Test void instructionsCoverAllColumnsAndSeparateExamplesFromRealData()throws Exception{
        try(var wb=CatalogV2Workbook.create()){
            assertThat(wb.getSheet("HUONG_DAN").getRow(1).getCell(1).getStringCellValue()).isEqualTo(CatalogV2Workbook.VERSION);
            var rules=wb.getSheet("QUY_TAC_COT");
            assertThat(rules.getRow(0).getCell(4).getStringCellValue()).isEqualTo("Ví dụ minh họa");
            for(var sheet:CatalogV2Workbook.HEADERS.entrySet())for(var field:sheet.getValue()){
                long matches=java.util.stream.StreamSupport.stream(rules.spliterator(),false).skip(1).filter(r->r.getCell(0).getStringCellValue().equals(sheet.getKey())&&r.getCell(1).getStringCellValue().equals(field)&&!r.getCell(3).getStringCellValue().isBlank()).count();assertThat(matches).as(sheet.getKey()+"/"+field).isEqualTo(1);
            }
            assertThat(wb.getSheet("VI_DU_DUNG_SAI").getLastRowNum()).isGreaterThan(10);
            assertThat(wb.getSheet("KIEM_TRA_TRUOC_NHAP").getLastRowNum()).isEqualTo(10);
            assertThat(rules.getRow(1).getCell(3).getCellStyle().getWrapText()).isTrue();
            CatalogV2Workbook.append(wb,"TRUONG",java.util.Map.of("ma_truong","TRUONG_MAU","ten_truong","Chỉ là kiểm thử"));
            try(var out=new ByteArrayOutputStream()){wb.write(out);var read=CatalogV2Workbook.read(out.toByteArray());assertThat(read.get("TRUONG")).hasSize(1);assertThat(read).doesNotContainKeys("HUONG_DAN","QUY_TAC_COT","VI_DU_DUNG_SAI","KIEM_TRA_TRUOC_NHAP");}
        }
    }
    @Test void instructionSheetsCannotHideExcelFormulas()throws Exception{
        try(var wb=CatalogV2Workbook.create();var out=new ByteArrayOutputStream()){
            CatalogV2Workbook.append(wb,"TRUONG",java.util.Map.of("ma_truong","TRUONG_MAU"));
            wb.getSheet("VI_DU_DUNG_SAI").getRow(1).getCell(1).setCellFormula("1+1");wb.write(out);
            assertThatThrownBy(()->CatalogV2Workbook.read(out.toByteArray())).isInstanceOf(ApiException.class).hasMessageContaining("VI_DU_DUNG_SAI");
        }
    }
}
