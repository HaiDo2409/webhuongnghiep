package vn.edu.huongnghiep;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import vn.edu.huongnghiep.config.*;
import vn.edu.huongnghiep.modules.auth.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

@WebMvcTest(controllers=AuthController.class,properties={"app.google-enabled=true","GOOGLE_CLIENT_ID=test-client-id","GOOGLE_CLIENT_SECRET=test-client-secret","GOOGLE_REDIRECT_URI=http://localhost:5173/login/oauth2/code/google"})
@Import({SecurityConfig.class,GoogleLoginConfig.class})
class GoogleLoginSecurityTest {
    @Autowired MockMvc mvc;
    @MockitoBean CurrentActor actor;@MockitoBean LocalUserDetailsService localUsers;@MockitoBean GoogleAccountService googleAccounts;
    @Test void configuredGoogleLoginUsesOidcStateAndCallback()throws Exception {
        mvc.perform(get("/api/auth/config")).andExpect(status().isOk()).andExpect(jsonPath("$.googleEnabled").value(true));
        mvc.perform(get("/oauth2/authorization/google")).andExpect(status().is3xxRedirection())
            .andExpect(header().string("Location",allOf(startsWith("https://accounts.google.com/o/oauth2/v2/auth"),containsString("state="),containsString("nonce="),containsString("scope=openid"))));
    }
    @Test void callbackWithoutValidStateDoesNotAuthenticate()throws Exception {
        mvc.perform(get("/login/oauth2/code/google").param("code","invalid-code").param("state","invalid-state"))
            .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login?googleError=1"));
    }
}
