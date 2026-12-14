package chillroom.integration;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;

class SecurityIntegrationTest extends IntegrationTestBase {

    @Test
    void readWithoutTokenIsAllowed() {
        assertThat(send(GET, ARTICLES, null, null).status()).isEqualTo(200);
    }

    @Test
    void createWithoutTokenIsUnauthorized() {
        assertThat(send(POST, ARTICLES, null, ARTICLE_JSON).status()).isEqualTo(401);
    }

    @Test
    void createWithInvalidTokenIsUnauthorized() {
        assertThat(send(POST, ARTICLES, "garbage", ARTICLE_JSON).status()).isEqualTo(401);
    }

    @Test
    void createWithTokenSucceeds() {
        String token = newUserToken();
        assertSuccess(send(POST, ARTICLES, token, ARTICLE_JSON));
    }

    @Test
    void loginWithWrongPasswordIsUnauthorized() {
        String username = "user" + System.nanoTime();
        register(username, "1234");
        assertThat(login(username, "wrong").status()).isEqualTo(401);
    }

    @Test
    void ownerCanUpdateAndDeleteOwnArticle() {
        String token = newUserToken();
        long id = createArticle(token);
        assertSuccess(send(PUT, ARTICLES + "/" + id, token, ARTICLE_JSON));
        assertSuccess(send(DELETE, ARTICLES + "/" + id, token, null));
    }

    @Test
    void foreignUserCannotUpdateArticle() {
        long id = createArticle(newUserToken());
        String stranger = newUserToken();
        assertThat(send(PUT, ARTICLES + "/" + id, stranger, ARTICLE_JSON).status()).isEqualTo(403);
    }

    @Test
    void foreignUserCannotDeleteArticle() {
        long id = createArticle(newUserToken());
        String stranger = newUserToken();
        assertThat(send(DELETE, ARTICLES + "/" + id, stranger, null).status()).isEqualTo(403);
    }

    @Test
    void healthIsPublicAndWithoutDetails() {
        Reply reply = send(GET, "/actuator/health", null, null);
        assertThat(reply.status()).isEqualTo(200);
        assertThat(reply.body()).contains("\"status\":\"UP\"");
        assertThat(reply.body()).doesNotContain("components");
    }

    @Test
    void cachesEndpointIsNotAvailableWithoutToken() {
        assertThat(send(DELETE, "/actuator/caches", null, null).status()).isEqualTo(401);
    }

    @Test
    void cachesEndpointDoesNotExistEvenWithToken() {
        String token = newUserToken();
        assertThat(send(GET, "/actuator/caches", token, null).status()).isEqualTo(404);
        assertThat(send(DELETE, "/actuator/caches", token, null).status()).isEqualTo(404);
    }

    @Test
    void prometheusRequiresToken() {
        assertThat(send(GET, "/actuator/prometheus", null, null).status()).isEqualTo(401);
    }
}