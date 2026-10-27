package vn.edu.huongnghiep.config;

import org.springframework.context.annotation.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.client.registration.*;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;

@Configuration
@ConditionalOnProperty(name="app.google-enabled",havingValue="true")
public class GoogleLoginConfig {
    @Bean ClientRegistrationRepository googleClients(@Value("${GOOGLE_CLIENT_ID}") String clientId,@Value("${GOOGLE_CLIENT_SECRET}") String secret,
        @Value("${GOOGLE_REDIRECT_URI:http://localhost:5173/login/oauth2/code/google}") String redirect) {
        var client=CommonOAuth2Provider.GOOGLE.getBuilder("google").clientId(clientId).clientSecret(secret).scope("openid","email","profile").redirectUri(redirect).build();
        return new InMemoryClientRegistrationRepository(client);
    }
}
