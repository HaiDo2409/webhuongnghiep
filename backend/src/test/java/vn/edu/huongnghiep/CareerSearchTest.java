package vn.edu.huongnghiep;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import vn.edu.huongnghiep.infrastructure.persistence.*;
import vn.edu.huongnghiep.modules.careers.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class CareerSearchTest {
    @Test void searchUsesOnlyWholeWordsInNamesAndSupportsUnaccentedInput() {
        var mapper = new ObjectMapper();
        var repository = mock(CareerRepository.class);
        var service = new CareerCatalogService(repository, null, null, null, mapper,
            mock(JdbcTemplate.class), null, mock(SalaryReferenceService.class));
        var singer = new CareerEntity(); singer.id="singer"; singer.onetCode="27-2042";
        singer.data=mapper.createObjectNode().put("nameVi","Nghệ sĩ hát").put("nameEn","Singer");
        var doctor = new CareerEntity(); doctor.id="doctor"; doctor.onetCode="29-0000";
        doctor.data=mapper.createObjectNode().put("nameVi","Bác sĩ phát hiện bệnh").put("description","Hát giúp thư giãn");
        when(repository.findByPublishedTrue()).thenReturn(List.of(singer,doctor));
        for (String query : List.of("hát", "hat", "  HÁT  ", "nghe si hat", "Singer")) {
            assertThat(service.search(query,null,null,null,null,null,0,24,new MockHttpSession()).items())
                .extracting(n->n.path("id").asText()).containsExactly("singer");
        }
        for (String query : List.of("thư giãn", "27-2042", "inger"))
            assertThat(service.search(query,null,null,null,null,null,0,24,new MockHttpSession()).total()).isZero();
        assertThat(service.search("phát",null,null,null,null,null,0,24,new MockHttpSession()).items())
            .extracting(n->n.path("id").asText()).containsExactly("doctor");
        var nuclear=new CareerEntity();nuclear.id="nuclear";nuclear.onetCode="17-2161";
        nuclear.data=mapper.createObjectNode().put("nameVi","Kỹ sư năng lượng hạt nhân");
        when(repository.findByPublishedTrue()).thenReturn(List.of(singer,doctor,nuclear));
        assertThat(service.search("hát",null,null,null,null,null,0,24,new MockHttpSession()).items())
            .extracting(n->n.path("id").asText()).containsExactly("singer");
        assertThat(service.search("hat",null,null,null,null,null,0,24,new MockHttpSession()).items())
            .extracting(n->n.path("id").asText()).containsExactlyInAnyOrder("singer","nuclear");
    }
}
