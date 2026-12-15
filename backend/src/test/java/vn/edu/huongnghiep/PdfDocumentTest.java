package vn.edu.huongnghiep;
import org.junit.jupiter.api.Test;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.interactive.action.PDActionJavaScript;
import vn.edu.huongnghiep.modules.documents.DocumentService;
import vn.edu.huongnghiep.shared.ApiException;
import static org.junit.jupiter.api.Assertions.*;
class PdfDocumentTest {
 static byte[] pdf(boolean script)throws Exception {try(var d=new PDDocument();var out=new java.io.ByteArrayOutputStream()){d.addPage(new PDPage());if(script)d.getDocumentCatalog().setOpenAction(new PDActionJavaScript("app.alert('test')"));d.save(out);return out.toByteArray();}}
 @Test void ordinaryPdfIsAccepted()throws Exception{assertDoesNotThrow(()->DocumentService.validate(pdf(false)));}
 @Test void activePdfIsRejected()throws Exception{assertThrows(ApiException.class,()->DocumentService.validate(pdf(true)));}
 @Test void fakeEmptyAndOversizedPdfAreRejected(){for(byte[] bytes:new byte[][]{new byte[0],"%PDF-pretend".getBytes(),new byte[10*1024*1024+1]})assertThrows(ApiException.class,()->DocumentService.validate(bytes));}
 @Test void encryptedPdfIsRejected()throws Exception{try(var d=new PDDocument();var out=new java.io.ByteArrayOutputStream()){d.addPage(new PDPage());d.protect(new org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy("owner","reader",new org.apache.pdfbox.pdmodel.encryption.AccessPermission()));d.save(out);assertThrows(ApiException.class,()->DocumentService.validate(out.toByteArray()));}}
}
