package vn.edu.huongnghiep.modules.careers;

import java.util.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/** Instructions share the same source for template, full export and the separate rulebook. */
final class CatalogV2Guide {
    private CatalogV2Guide() {}
    static final Set<String> SHEETS=Set.of("HUONG_DAN","QUY_TAC_COT","VI_DU_DUNG_SAI","KIEM_TRA_TRUOC_NHAP");
    private static final Map<String,Set<String>> REQUIRED=Map.of(
        "TRUONG",Set.of("ma_truong","ten_truong"),
        "NGANH_DAO_TAO",Set.of("ma_lien_ket","ten_nganh"),
        "NGHE_NGHIEP",Set.of("ma_nghe","ten_tieng_viet","ten_tieng_anh","holland","mo_ta"),
        "CHUONG_TRINH",Set.of("ma_lien_ket","ma_truong","ten_chuong_trinh","nam_tuyen_sinh"),
        "DIEM_CHUAN",Set.of("ma_chuong_trinh","nam","phuong_thuc","diem"),
        "TAG",Set.of("ma_tag","ten_tag"),
        "TAG_NGHE",Set.of("ma_nghe","ma_tag"),
        "TAG_CHUONG_TRINH",Set.of("ma_chuong_trinh","ma_tag"),
        "LOAI_TRU_GOI_Y",Set.of("ma_nghe","ma_chuong_trinh"));
    static void add(XSSFWorkbook wb) {
        table(wb,"HUONG_DAN",List.of("Mục","Quy tắc và cách thực hiện"),new int[]{30,110},List.of(
            List.of("Phiên bản",CatalogV2Workbook.VERSION),
            List.of("Đọc trước","Đọc HUONG_DAN, tra QUY_TAC_COT khi điền từng cột, xem VI_DU_DUNG_SAI và đánh dấu KIEM_TRA_TRUOC_NHAP trước khi tải file lên web."),
            List.of("1. Chọn đúng file","Sửa danh mục đã có: chọn Xuất dữ liệu hiện tại. Thêm dữ liệu: dùng Tải mẫu Excel mới. Giữ sheet HUONG_DAN và ô phiên bản B2; không đổi tên sheet hoặc tiêu đề cột."),
            List.of("2. Điền theo thứ tự","TRUONG → NGANH_DAO_TAO → NGHE_NGHIEP → CHUONG_TRINH → DIEM_CHUAN → TAG → TAG_NGHE / TAG_CHUONG_TRINH / LOAI_TRU_GOI_Y. Chỉ điền phần cần cập nhật; có thể tham chiếu mã đã có trên website."),
            List.of("3. Kiểm tra trên web","Lưu .xlsx, chọn file → Kiểm tra & xem trước. Đối chiếu từng dòng thêm/sửa và giá trị trước/sau. Có lỗi: sửa đúng sheet, dòng, cột được báo rồi tải lại. Xem trước chưa ghi dữ liệu danh mục."),
            List.of("4. Xác nhận","Chỉ bấm Xác nhận nhập khi đã kiểm tra. Các sheet được áp dụng cùng một lần; nếu dữ liệu thay đổi sau xem trước, phải kiểm tra lại. Hoàn tác có xác nhận và chỉ thực hiện khi dữ liệu/liên kết liên quan chưa bị sửa tiếp."),
            List.of("Giới hạn file","Chỉ .xlsx, tối đa 10 MB, 20.000 dòng dữ liệu mỗi sheet và 16 sheet. Dòng 1 là tiêu đề. Không dùng macro, công thức Excel (kể cả =SUM), liên kết workbook ngoài hoặc ô lỗi. Dán dưới dạng Giá trị / Paste Values."),
            List.of("Nhập mã","Định dạng ô mã là Text trước khi gõ/dán. Giữ mã từ bản xuất để sửa đúng bản ghi. Không đổi mã để đổi tên; sửa cột tên. Không tự tạo mã ngành chính thức hoặc mã O*NET nếu chưa có căn cứ."),
            List.of("Khi cập nhật","Chỉ mã là bắt buộc để xác định bản ghi đã có; cột/dòng/sheet không cung cấp được giữ nguyên. Khi thêm mới, điền các cột bắt buộc trong QUY_TAC_COT và các cột bắt buộc theo điều kiện."),
            List.of("Ô trống và #XOA","Ô trống giữ giá trị cũ, không xóa dữ liệu và không được hiểu là 0. #XOA chỉ dùng để xóa giá trị tùy chọn được cho phép hoặc bỏ mốc ở cột diem. Không dùng cho mã, tên, mô tả hoặc Holland. Muốn ẩn nội dung: nhập FALSE ở cột trạng thái."),
            List.of("Gắn / gỡ tag","Mỗi dòng là một cặp mã. GAN thêm đúng cặp, GO gỡ đúng cặp; các tag khác giữ nguyên. Không gộp nghề/chương trình bằng tên gần giống. Nếu không muốn đổi quan hệ, bỏ dòng hoặc sheet liên kết đó."),
            List.of("Loại trừ gợi ý","LOAI_TRU loại một cặp nghề–chương trình khỏi gợi ý; KHOI_PHUC bỏ loại trừ để gợi ý trở lại theo tag hiện có. Khôi phục không tạo gợi ý nếu hai bên không có tag chung đang hoạt động."),
            List.of("Điểm và thang","Ghi điểm bằng số với dấu chấm, tối đa 2 số lẻ; THPT thang 30/40, HSA thang 150, TSA thang 100. Điền đúng năm/phương thức/thang, không lấy điểm sàn làm điểm chuẩn, không lấy năm khác thay ô thiếu."),
            List.of("Điểm HSA/TSA","Là điểm cuối cùng theo nguồn đã được chủ dữ liệu xác nhận; không tự quy đổi hay cộng ưu tiên/thưởng khi nhập. Chọn mốc 2026/2025/2024 và chỉ đối chiếu khi có điểm đúng năm; không suy diễn quy định các năm khác từ dữ liệu 2026."),
            List.of("Vị trí của mốc","WORKBOOK: điểm gốc theo phương thức; HISTORY: lịch sử THPT; CURRENT: mốc THPT hiện tại. HISTORY/CURRENT chỉ nhận THPT. Giữ vi_tri từ bản xuất; không chép cùng một mốc sang vị trí khác. Năm điểm không sau năm chương trình."),
            List.of("Công thức và tổ hợp","Chỉ sửa điểm thì giữ công thức/thang/tổ hợp. to_hop trong CHUONG_TRINH có thể là A00;D01 hoặc JSON code/subjects cho tổ hợp mới. to_hop trong DIEM_CHUAN chỉ là một mã của mốc (hoặc để trống khi phương thức không dùng tổ hợp)."),
            List.of("Nguồn và xác minh","Giữ URL nguồn và năm dữ liệu. TRUE ở cột xác minh chỉ dùng sau khi người nhập đã đối chiếu; không đổi hàng loạt FALSE thành TRUE. Ngành xác minh cần mã chính thức + URL; đề án xác minh cần URL + năm."),
            List.of("Trạng thái mặc định","Nghề/chương trình mới mặc định chưa công khai; trường/tag mới mặc định hoạt động. Điền TRUE/FALSE để chọn rõ trạng thái. Dữ liệu đang ẩn vẫn có thể được xuất để chỉnh sửa."),
            List.of("Lương ước tính","Nếu nhập lương, cần cả thấp/cao (số nguyên VND), kỳ MONTH, khu vực, năm và URL nguồn; thấp không vượt cao. Ví dụ 15000000, không ghi 15 triệu hoặc 15.000.000. Không coi lương tham khảo là cam kết thu nhập."),
            List.of("Nhóm/kỹ năng","Nhiều nhóm, kỹ năng, ngành tham khảo ngăn bằng dấu ;. Ví dụ Kỹ năng A;Kỹ năng B. Tên ngành tham khảo không tự thay thế việc gắn tag."),
            List.of("Cột nên giữ nguyên","revision phát hiện bản xuất đã cũ: không sửa/xóa để bỏ qua cảnh báo. du_lieu_bo_sung và ho_so_holland là cột JSON ẩn để bảo toàn thông tin; giữ nguyên khi sửa dữ liệu thông thường."),
            List.of("Chỉ là minh họa","Các ví dụ trong VI_DU_DUNG_SAI không phải thông tin trường, nghề, điểm chuẩn hay nguồn đã xác minh. Không chép vào dữ liệu thật nếu chưa thay bằng thông tin có căn cứ. Các sheet hướng dẫn không được nhập thành danh mục."),
            List.of("Phạm vi file","Chỉ là danh mục. Không chứa tài khoản, bài làm học sinh, mật khẩu, PDF, bản tin hoặc cấu hình riêng; không thay thế bản sao lưu database.")
        ));
        var rows=new ArrayList<List<String>>();
        for(var entry:CatalogV2Workbook.HEADERS.entrySet())for(String field:entry.getValue())rows.add(List.of(entry.getKey(),field,REQUIRED.get(entry.getKey()).contains(field)?"Có khi thêm mới":"Không; xem điều kiện",rule(entry.getKey(),field),example(entry.getKey(),field)));
        table(wb,"QUY_TAC_COT",List.of("Sheet","Cột trong file","Bắt buộc","Quy tắc / điều kiện","Ví dụ minh họa"),new int[]{24,29,24,100,42},rows);
        table(wb,"VI_DU_DUNG_SAI",List.of("Tình huống","Điền đúng","Điền sai / cần tránh","Lý do / cách sửa"),new int[]{30,55,48,85},List.of(
            List.of("Mã nghề","15-1252.00 (ô dạng Text)","15-1252 hoặc một mã tự đoán","Dùng đúng O*NET; nếu sửa nghề đã có, giữ mã từ bản xuất."),
            List.of("Giữ mã để đổi tên","Giữ ma_truong=TRUONG_MAU; sửa ten_truong","Đổi ma_truong để thay tên trường","Đổi mã có thể tạo bản ghi khác; tên không phải khóa cập nhật."),
            List.of("Mã ngành chưa xác minh","Để trống ma_nganh_chinh_thuc; da_xac_minh=FALSE","Tự điền mã gần giống và đánh TRUE","Chỉ nhập mã ngành chính thức khi có nguồn đối chiếu."),
            List.of("Tổ hợp chương trình","A00;D01","A00 + D01","Dùng dấu ; để tách mã; với tổ hợp mới chưa nhận diện, cần khai rõ code/subjects."),
            List.of("Một mốc THPT","nam=2025; phuong_thuc=THPT; thang_diem=30; diem=24.5","diem=24,5 hoặc 24.5% hoặc =SUM(…) ","Dùng dấu chấm và giá trị số; không nhập phần trăm hoặc công thức Excel."),
            List.of("Mốc THPT thang 40","Giữ thang_diem=40 và công thức tương ứng","Chuyển thang thành 30 nhưng giữ nguyên điểm","Không tự quy đổi hoặc đổi công thức khi chỉ sửa nội dung."),
            List.of("Mốc HSA/TSA","WORKBOOK; HSA / 150 / 123.45 hoặc TSA / 100 / 65.1","HSA / 100 / 123.45 hoặc TSA / 100 / 101","Điểm và thang phải khớp phương thức; đây chỉ là các số minh họa."),
            List.of("Chưa có điểm","Bỏ dòng mốc mới hoặc giữ ô thiếu trong bản xuất","Nhập 0 để thay chỗ trống","0 là một điểm thật; không đại diện cho thiếu dữ liệu."),
            List.of("Bỏ mốc đã có","Giữ khóa mốc; nhập #XOA vào diem","Xóa dòng và cho rằng mốc đã bị xóa","Dòng vắng giữ dữ liệu cũ; bỏ mốc phải là thao tác rõ ràng."),
            List.of("Thêm/gỡ tag nghề","ma_nghe=15-1252.00; ma_tag=TAG_MAU; thao_tac=GAN hoặc GO","Điền tên tag thay ma_tag; lặp lại cùng cặp nhiều dòng","Hai mã phải tồn tại hoặc được khai trong cùng file; không trùng cặp."),
            List.of("Không muốn sửa trạng thái","Bỏ trống cong_khai khi cập nhật","Điền Có / Không hoặc 1 / 0","Dùng TRUE/FALSE khi muốn đổi trạng thái, không tự dịch giá trị."),
            List.of("Lương","15000000; 25000000; MONTH; khu vực/năm/nguồn đầy đủ","15 triệu; 25 triệu hoặc chỉ nhập một đầu lương","Ghi số nguyên VND, đủ hai đầu và nguồn; đây là ví dụ định dạng."),
            List.of("Nguồn tham khảo","https://example.org/nguon-minh-hoa","example.org hoặc ghi Đã xác minh vào ô URL","Cần URL đầy đủ. example.org chỉ minh họa, phải thay bằng nguồn thật."),
            List.of("File cũ hơn dữ liệu trên web","Xuất lại file mới, đối chiếu và sửa lại","Xóa revision để cố nhập đè","Dữ liệu có thể đã được người khác sửa; cần xem trước lại.")
        ));
        table(wb,"KIEM_TRA_TRUOC_NHAP",List.of("STT","Nội dung cần kiểm tra","Tự đánh dấu"),new int[]{8,120,24},List.of(
            List.of("1","Dùng đúng mẫu v2 hoặc bản xuất hiện tại; đã lưu thêm một bản file trước khi sửa.",""),
            List.of("2","Giữ HUONG_DAN/B2, tên sheet, dòng tiêu đề và mã liên kết; mã ở dạng Text.",""),
            List.of("3","Bản ghi mới đủ cột bắt buộc và thông tin theo điều kiện; không trùng mã hoặc cặp liên kết.",""),
            List.of("4","Mã trường/ngành/nghề/chương trình/tag tham chiếu tồn tại trong file hoặc trên website.",""),
            List.of("5","Điểm đúng năm, phương thức, tổ hợp và thang; không điền 0 thay ô thiếu; không đổi công thức ngoài ý muốn.",""),
            List.of("6","TRUE/FALSE đúng trạng thái mong muốn; các cờ xác minh có đối chiếu; nguồn/năm được giữ.",""),
            List.of("7","GAN/GO, LOAI_TRU/KHOI_PHUC và #XOA chỉ xuất hiện ở những nơi thực sự muốn thay đổi.",""),
            List.of("8","Không macro, công thức Excel, liên kết file ngoài hoặc ô lỗi; đã lưu .xlsx trong giới hạn dung lượng/dòng.",""),
            List.of("9","Trên web: bấm Kiểm tra & xem trước, sửa hết lỗi và đọc giá trị trước/sau của từng loại dữ liệu.",""),
            List.of("10","Chỉ xác nhận sau khi xem trước đúng; kiểm tra danh mục sau nhập. Nếu cần hoàn tác, không tiếp tục sửa các bản ghi liên quan.","")
        ));
    }
    private static String rule(String sheet,String f){
        if(f.equals("revision"))return "Giữ nguyên từ bản xuất. Khi thêm mới có thể trống. Có cảnh báo dữ liệu cũ: xuất lại, không xóa số để nhập đè.";
        if(f.equals("du_lieu_bo_sung")||f.equals("ho_so_holland"))return "Cột JSON ẩn được giữ từ bản xuất để bảo toàn dữ liệu. Không cần sửa khi cập nhật thông thường.";
        if(f.equals("ma_nghe"))return "Nghề mới: mã O*NET dạng 15-1252.00. Liên kết: tham chiếu đúng mã nghề. Bản ghi cũ chưa có O*NET: giữ khóa đã xuất.";
        if(f.equals("ma_truong"))return "Trường mới: 2–100 chữ hoa A–Z, số, _ hoặc -. Trong CHUONG_TRINH: dùng mã trường đã có hoặc được khai ở TRUONG.";
        if(f.equals("ma_tag"))return "Tag mới: 2–60 chữ hoa A–Z, số, _ hoặc -. Liên kết: dùng đúng mã tag. Mã tag cũ giữ nguyên từ bản xuất.";
        if(f.equals("ma_nganh_chinh_thuc"))return "Tối đa 30 ký tự; chỉ điền mã ngành chính thức đã đối chiếu. Không bắt buộc nếu da_xac_minh=FALSE; không được tự đoán.";
        if(f.equals("ma_nganh"))return "Mã ngành/chương trình do trường công bố, tối đa 30 ký tự; không tự lấy mã trường hoặc O*NET làm mã ngành.";
        if(f.equals("ma_lien_ket"))return "Khóa ổn định tối đa 100 ký tự. Bản mới có thể dùng một mã riêng không trùng; bản cập nhật giữ nguyên khóa từ file xuất.";
        if(f.equals("ma_lien_ket_nganh"))return "Tham chiếu khóa trong NGANH_DAO_TAO hoặc ngành đã có. Trống giữ liên kết cũ; #XOA bỏ liên kết ngành nếu thực sự muốn.";
        if(f.equals("ma_chuong_trinh"))return "Tham chiếu đúng ma_lien_ket của CHUONG_TRINH trong file hoặc chương trình đã có trên website.";
        if(f.equals("thao_tac"))return sheet.equals("LOAI_TRU_GOI_Y")?"LOAI_TRU hoặc KHOI_PHUC; trống mặc định LOAI_TRU. Một dòng cho một cặp nghề–chương trình.":"GAN hoặc GO; trống mặc định GAN. Mỗi dòng một cặp mã; các quan hệ khác giữ nguyên.";
        if(f.equals("to_hop"))return sheet.equals("CHUONG_TRINH")?"Các mã ngăn bằng ; (A00;D01), hoặc JSON code/subjects cho tổ hợp mới với đúng ba môn; không trùng mã.":"Một mã tổ hợp của mốc THPT; với mốc theo phương thức không dùng tổ hợp thì để trống. Không nhập danh sách nhiều tổ hợp trong ô này.";
        if(f.equals("phuong_thuc"))return "THPT, HSA, TSA, SPT hoặc VACT. Không tự chuyển điểm giữa các phương thức. SPT/VACT hiện lưu tham khảo.";
        if(f.equals("vi_tri"))return "WORKBOOK / HISTORY / CURRENT; trống mặc định WORKBOOK. HISTORY/CURRENT chỉ THPT. Giữ vị trí từ bản xuất khi cập nhật.";
        if(f.equals("thang_diem"))return sheet.equals("CHUONG_TRINH")?"Thang THPT 30 hoặc 40, phải phù hợp công thức. Trống giữ thang đã có; không tự đổi khi chỉ sửa điểm.":"THPT: 30/40; HSA:150; TSA:100. Điền rõ đúng thang; SPT/VACT cần thang theo nguồn (tối đa 10000).";
        if(f.equals("diem"))return "Điểm trong thang, tối đa hai số lẻ, dấu chấm; mốc mới phải có điểm. Trống giữ mốc cũ; #XOA bỏ mốc đã có. Không dùng 0 thay thiếu dữ liệu.";
        if(f.equals("cong_thuc"))return "Giữ nguyên khi chỉ sửa nội dung/điểm. Chỉ dùng công thức được hệ thống hỗ trợ để tính; mô tả khác chỉ tham khảo. Không nhập công thức Excel bắt đầu bằng =.";
        if(f.equals("holland"))return "1–6 chữ R/I/A/S/E/C, không lặp và giữ thứ tự. Ví dụ RI. Không dùng dấu phẩy hoặc khoảng trắng giữa các chữ.";
        if(f.equals("nhom_stem"))return "Mã nhóm STEM ngăn bằng ;, dùng S/T/E/M/OTHER. Trống giữ cũ; #XOA bỏ danh sách tùy chọn.";
        if(Set.of("nhom_nganh","nganh_tham_khao","ky_nang").contains(f))return "Nhiều mục ngăn bằng ;, mỗi tên tối đa 255 ký tự, tối đa 100 mục. Trống giữ cũ; #XOA bỏ danh sách. Tên ngành tham khảo không tự gắn tag.";
        if(f.startsWith("luong_"))return "Số nguyên VND tối đa 12 chữ số. Nếu có lương, bắt buộc đủ thấp + cao + MONTH + khu vực + năm + nguồn; thấp ≤ cao. #XOA cần xử lý cả hai đầu nếu bỏ khoảng lương.";
        if(f.equals("ky_luong"))return "MONTH (VND/tháng), bắt buộc khi nhập mức lương.";
        if(f.equals("khu_vuc_luong"))return "Khu vực tham khảo của lương, bắt buộc khi nhập lương; không lấy lương nước ngoài suy thành lương Việt Nam.";
        if(f.equals("nam_luong"))return "Số nguyên 2000–2100; bắt buộc khi nhập lương.";
        if(f.equals("nguon_luong"))return "URL HTTP/HTTPS của nguồn lương, bắt buộc khi nhập lương. Giữ nhãn lương ước tính.";
        if(f.equals("cong_khai"))return "TRUE hoặc FALSE. Bản cập nhật trống giữ trạng thái. Mới: nghề/chương trình FALSE; trường TRUE.";
        if(f.equals("hoat_dong"))return "TRUE hoặc FALSE; tag mới mặc định TRUE. FALSE ngừng tag tham gia gợi ý, không xóa quan hệ đã có.";
        if(f.startsWith("da_xac_minh"))return "TRUE/FALSE; chỉ TRUE sau đối chiếu. Ngành xác minh cần mã chính thức + URL; đề án xác minh cần URL + năm. Không tự đánh TRUE hàng loạt.";
        if(f.equals("co_the_so_sanh"))return "TRUE/FALSE sau đối chiếu năm/phương thức/tổ hợp/công thức/thang. Không tự TRUE chỉ vì cùng thang điểm.";
        if(f.contains("nguon")||f.equals("website"))return "URL HTTP/HTTPS đầy đủ, tối đa 2000 ký tự. Trống giữ cũ; #XOA bỏ giá trị tùy chọn. Không bỏ nguồn nếu vẫn xác nhận dữ liệu đã được đối chiếu.";
        if(f.startsWith("nam_")||f.equals("nam"))return "Số nguyên 2000–2100; năm điểm không sau năm chương trình. Trống giữ cũ khi cập nhật; không điền năm dưới dạng ngày tháng.";
        if(f.equals("ten_tag"))return "Tên tag từ 1–160 ký tự, không trùng sau chuẩn hóa khoảng trắng/hoa thường. Đổi tên không đổi ma_tag.";
        if(f.startsWith("ten_"))return "Tên từ 1–255 ký tự. Không dùng #XOA; khi cập nhật, trống giữ tên cũ.";
        if(f.equals("mo_ta"))return "Nội dung tiếng Việt từ 1–2000 ký tự khi thêm nghề; không #XOA. Khi cập nhật, trống giữ cũ.";
        if(f.equals("trien_vong"))return "Nội dung tham khảo tối đa 2000 ký tự; nên kèm khu vực, năm và nguồn để người đọc hiểu phạm vi.";
        if(f.equals("khu_vuc_trien_vong"))return "Khu vực áp dụng của nội dung triển vọng, tối đa 2000 ký tự.";
        return "Văn bản tối đa 2000 ký tự; trống giữ giá trị cũ khi cập nhật. Xem HUONG_DAN trước khi dùng #XOA.";
    }
    private static String example(String sheet,String f){return switch(f){
        case "ma_truong"->"TRUONG_MAU";case "ma_nghe"->"15-1252.00";case "ma_tag"->"TAG_MAU";
        case "ma_lien_ket"->sheet.equals("NGANH_DAO_TAO")?"nganh-minh-hoa":"ct-minh-hoa-2026";
        case "ma_lien_ket_nganh"->"nganh-minh-hoa";case "ma_chuong_trinh"->"ct-minh-hoa-2026";
        case "holland"->"RI";case "to_hop"->sheet.equals("CHUONG_TRINH")?"A00;D01":"A00";
        case "phuong_thuc"->"THPT";case "vi_tri"->"WORKBOOK";case "thang_diem"->"30";case "diem"->"24.5";
        case "thao_tac"->sheet.equals("LOAI_TRU_GOI_Y")?"LOAI_TRU":"GAN";
        case "luong_thap_vnd"->"15000000";case "luong_cao_vnd"->"25000000";case "ky_luong"->"MONTH";case "nhom_stem"->"S;T";
        case "cong_thuc"->"THPT_STANDARD_30";
        default->f.startsWith("da_xac_minh")||f.equals("co_the_so_sanh")?"FALSE":f.equals("cong_khai")||f.equals("hoat_dong")?"TRUE":f.startsWith("nam_")||f.equals("nam")?"2026":f.contains("nguon")||f.equals("website")?"https://example.org/nguon-minh-hoa":"";
    };}
    private static void table(XSSFWorkbook wb,String name,List<String> headers,int[] widths,List<List<String>> values){
        var sh=wb.createSheet(name);var head=wb.createCellStyle();head.setFillForegroundColor(IndexedColors.DARK_TEAL.getIndex());head.setFillPattern(FillPatternType.SOLID_FOREGROUND);head.setWrapText(true);head.setVerticalAlignment(VerticalAlignment.CENTER);var font=wb.createFont();font.setBold(true);font.setColor(IndexedColors.WHITE.getIndex());head.setFont(font);
        var body=wb.createCellStyle();body.setWrapText(true);body.setVerticalAlignment(VerticalAlignment.TOP);var alt=wb.createCellStyle();alt.cloneStyleFrom(body);alt.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());alt.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        var row=sh.createRow(0);row.setHeightInPoints(32);for(int i=0;i<headers.size();i++){var c=row.createCell(i);c.setCellValue(headers.get(i));c.setCellStyle(head);sh.setColumnWidth(i,widths[i]*256);}
        for(int n=0;n<values.size();n++){row=sh.createRow(n+1);int lines=1;for(int i=0;i<values.get(n).size();i++){String text=values.get(n).get(i);var c=row.createCell(i);c.setCellValue(text);c.setCellStyle(n%2==0?body:alt);lines=Math.max(lines,(int)Math.ceil(text.length()/(widths[i]*0.85)));}row.setHeightInPoints(Math.min(120,Math.max(32,lines*16+10)));}
        sh.createFreezePane(0,1);sh.setDisplayGridlines(false);sh.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(0,values.size(),0,headers.size()-1));sh.getPrintSetup().setLandscape(true);sh.setFitToPage(true);sh.getPrintSetup().setFitWidth((short)1);sh.getPrintSetup().setFitHeight((short)0);sh.setRepeatingRows(new org.apache.poi.ss.util.CellRangeAddress(0,0,-1,-1));
    }
}
