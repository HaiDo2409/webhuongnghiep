package vn.edu.huongnghiep;

import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import com.fasterxml.jackson.databind.ObjectMapper;
import vn.edu.huongnghiep.infrastructure.persistence.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;

@SpringBootTest(properties={"app.local-admin-enabled=false","app.google-enabled=false","app.seed-enabled=true","spring.datasource.url=${TEST_DATABASE_URL}","spring.datasource.username=${TEST_DATABASE_USERNAME}","spring.datasource.password=${TEST_DATABASE_PASSWORD}"})
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named="LOCAL_POSTGRES_TEST",matches="true")
@Transactional
class ClassroomIntegrationTest {
    @Autowired MockMvc mvc;@Autowired UserRepository users;@Autowired JdbcTemplate jdbc;@Autowired ObjectMapper mapper;@Autowired QuizVersionRepository versions;
    UserEntity admin,teacher,other,student;UUID classroom;
    UserEntity account(String role){var u=new UserEntity();u.id=UUID.randomUUID();u.localUsername="test_"+u.id.toString().substring(0,12);u.passwordHash="test-only";u.role=role;u.active=true;u.email="";u.displayName=role;u.createdAt=Instant.now();return users.saveAndFlush(u);}
    @BeforeEach void setup(){admin=account("ADMIN");teacher=account("TEACHER");other=account("TEACHER");student=account("STUDENT");classroom=UUID.randomUUID();jdbc.update("insert into classrooms(id,name,academic_year,join_code) values(?,?,?,?)",classroom,"Lớp thử "+classroom,"2026–2027",classroom.toString().substring(0,18).toUpperCase(Locale.ROOT));jdbc.update("insert into classroom_teachers values(?,?)",classroom,teacher.id);}
    String body(Object value)throws Exception{return mapper.writeValueAsString(value);}
    String base(){return "/api/teacher/classes/"+classroom;}
    @Test void onlyAssignedTeacherCanReadOrApproveClass()throws Exception{
        mvc.perform(get(base()+"/members")).andExpect(status().isUnauthorized());
        for(var u:List.of(student,other))mvc.perform(get(base()+"/overview").with(user(u.id.toString()))).andExpect(status().isForbidden());
        mvc.perform(get(base()+"/overview").with(user(teacher.id.toString()))).andExpect(status().isOk()).andExpect(jsonPath("$.counts.students").value(0));
        mvc.perform(post("/api/me/classes/join").with(user(student.id.toString())).with(csrf()).contentType("application/json").content(body(Map.of("code",classroom.toString().substring(0,18))))).andExpect(status().isOk());
        mvc.perform(get(base()+"/students/"+student.id+"/results").with(user(teacher.id.toString()))).andExpect(status().isNotFound());
        var review=put(base()+"/members/"+student.id).with(user(other.id.toString())).with(csrf()).contentType("application/json").content("{\"status\":\"APPROVED\"}");mvc.perform(review).andExpect(status().isForbidden());
        mvc.perform(put(base()+"/members/"+student.id).with(user(teacher.id.toString())).with(csrf()).contentType("application/json").content("{\"status\":\"APPROVED\"}")).andExpect(status().isOk());
        mvc.perform(get(base()+"/overview").with(user(teacher.id.toString()))).andExpect(status().isOk()).andExpect(jsonPath("$.counts.students").value(1));
        mvc.perform(get(base()+"/students/"+student.id+"/results").with(user(teacher.id.toString()))).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
        jdbc.update("delete from classroom_teachers where user_id=?",teacher.id);
        mvc.perform(get(base()+"/students/"+student.id+"/results").with(user(teacher.id.toString()))).andExpect(status().isForbidden());
    }
    @Test void roleChangesAndInactiveClassesRevokeTeacherAccess()throws Exception{
        jdbc.update("update classrooms set active=false where id=?",classroom);
        mvc.perform(get(base()+"/members").with(user(teacher.id.toString()))).andExpect(status().isForbidden());
        mvc.perform(get(base()+"/members").with(user(admin.id.toString()))).andExpect(status().isOk());
        teacher.role="STUDENT";users.saveAndFlush(teacher);
        mvc.perform(get("/api/teacher/classes").with(user(teacher.id.toString()))).andExpect(status().isForbidden());
    }
    @Test void googleAllowlistAndParentFormAreAdminOnlyAndSourcesStayUnverified()throws Exception{
        String accounts=body(Map.of("accounts",List.of(Map.of("email","TEST@EXAMPLE.COM","displayName","Học sinh","userId",student.id,"enabled",true))));
        mvc.perform(put("/api/admin/google-accounts").with(user(teacher.id.toString())).with(csrf()).contentType("application/json").content(accounts)).andExpect(status().isForbidden());
        mvc.perform(put("/api/admin/google-accounts").with(user(admin.id.toString())).with(csrf()).contentType("application/json").content(accounts)).andExpect(status().isOk());
        mvc.perform(get("/api/admin/google-accounts").with(user(admin.id.toString()))).andExpect(status().isOk()).andExpect(jsonPath("$[?(@.email=='test@example.com')].user_id").value(org.hamcrest.Matchers.contains(student.id.toString())));
        mvc.perform(put("/api/admin/parent-resources").with(user(admin.id.toString())).with(csrf()).contentType("application/json").content("{\"url\":\"https://forms.gle/example\",\"noEmailConfirmed\":false}")).andExpect(status().isOk());
        mvc.perform(get("/api/parent-resources")).andExpect(status().isOk()).andExpect(jsonPath("$.formUrl").value(""));
        mvc.perform(put("/api/admin/parent-resources").with(user(admin.id.toString())).with(csrf()).contentType("application/json").content("{\"url\":\"https://evil.example/forms\",\"noEmailConfirmed\":true}")).andExpect(status().isUnprocessableEntity());
    }
    @Test void personalHistoryIsPaginatedAndNeverLeaksAnotherStudent()throws Exception{
        var quiz=versions.findAll().getFirst();
        var normalized=new java.util.LinkedHashMap<String,Integer>();
        var codes=quiz.quizType.equals("HOLLAND")?new vn.edu.huongnghiep.modules.quizzes.domain.HollandScoringStrategy().dimensions():new vn.edu.huongnghiep.modules.quizzes.domain.MIScoringStrategy().dimensions();codes.forEach(c->normalized.put(c,50));
        for(int i=0;i<22;i++)jdbc.update("insert into quiz_results(id,user_id,quiz_version_id,answers,scores,normalized_scores) values(?,?,?,'{}',?::jsonb,?::jsonb)",UUID.randomUUID(),student.id,quiz.id,body(normalized),body(normalized));
        mvc.perform(get("/api/me/quiz-results/page").with(user(student.id.toString()))).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(22)).andExpect(jsonPath("$.items.length()").value(20));
        mvc.perform(get("/api/me/quiz-results/page").param("page","1").with(user(student.id.toString()))).andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(2));
        mvc.perform(get("/api/me/quiz-results/page").with(user(teacher.id.toString()))).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }
    @Test void separateAttemptsWithIdenticalAnswersAreSavedButRetryIsNotDuplicated()throws Exception{
        var quiz=versions.findByStatusOrderByQuizType("PUBLISHED").getFirst();
        Map<Integer,Integer> answers=new LinkedHashMap<>();quiz.questions.forEach(q->answers.put(q.path("id").asInt(),3));
        var session=new org.springframework.mock.web.MockHttpSession();
        String attempt=body(Map.of("quizVersionId",quiz.id,"answers",answers,"attemptId",UUID.randomUUID()));
        var first=mapper.readTree(mvc.perform(post("/api/quiz-results").session(session).with(user(student.id.toString())).with(csrf()).contentType("application/json").content(attempt)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        mvc.perform(post("/api/quiz-results").session(new org.springframework.mock.web.MockHttpSession()).with(user(student.id.toString())).with(csrf()).contentType("application/json").content(attempt)).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(first.path("id").asText()));
        String next=body(Map.of("quizVersionId",quiz.id,"answers",answers,"attemptId",UUID.randomUUID()));
        mvc.perform(post("/api/quiz-results").session(session).with(user(student.id.toString())).with(csrf()).contentType("application/json").content(next)).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(org.hamcrest.Matchers.not(first.path("id").asText())));
        mvc.perform(get("/api/me/quiz-results/page").with(user(student.id.toString()))).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(2));
    }
    @Test void admissionPlanReadsNullableAndPopulatedYear()throws Exception{
        var schoolId=jdbc.queryForObject("select id from schools where active limit 1",UUID.class);
        mvc.perform(get("/api/schools/"+schoolId+"/admission-plan")).andExpect(status().isOk());
        jdbc.update("update schools set admission_plan_url='https://example.edu.vn/2026',admission_plan_year=2026,admission_plan_verified=true where id=?",schoolId);
        mvc.perform(get("/api/schools/"+schoolId+"/admission-plan")).andExpect(status().isOk()).andExpect(jsonPath("$.year").value(2026)).andExpect(jsonPath("$.verified").value(true));
        mvc.perform(get("/api/admin/schools/"+schoolId+"/admission-plan").with(user(admin.id.toString()))).andExpect(status().isOk()).andExpect(jsonPath("$.year").value(2026));
    }
    @Autowired vn.edu.huongnghiep.modules.auth.GoogleAccountService googleAccounts;
    @Test void existingGoogleSessionIsDeniedWhenApprovalIsRevoked()throws Exception{
        jdbc.update("insert into approved_google_accounts(email,display_name,user_id) values('approved-session@example.com','Học sinh',?)",student.id);
        var google=org.mockito.Mockito.mock(org.springframework.security.oauth2.core.oidc.user.OidcUser.class);
        org.mockito.Mockito.when(google.getEmailVerified()).thenReturn(true);org.mockito.Mockito.when(google.getEmail()).thenReturn("approved-session@example.com");org.mockito.Mockito.when(google.getSubject()).thenReturn("classroom-test-google-subject");
        googleAccounts.accept(google);
        mvc.perform(get("/api/users/me").with(oidcLogin().idToken(t->t.subject("classroom-test-google-subject")))).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(student.id.toString()));
        jdbc.update("update approved_google_accounts set enabled=false where user_id=?",student.id);
        mvc.perform(get("/api/users/me").with(oidcLogin().idToken(t->t.subject("classroom-test-google-subject")))).andExpect(status().isForbidden());
        // Revoking Google alone intentionally preserves the existing password login.
        mvc.perform(get("/api/users/me").with(user(student.id.toString()))).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(student.id.toString()));
    }
}
