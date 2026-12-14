package chillroom.integration;

import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;

class PaginationIntegrationTest extends IntegrationTestBase {

    private static final String PODCASTS = "/api/podcasts";

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    void sizeLimitsNumberOfArticles() {
        String token = newUserToken();
        createArticle(token);
        createArticle(token);
        createArticle(token);

        Reply reply = send(GET, ARTICLES + "?page=0&size=2", null, null);

        assertThat(reply.status()).isEqualTo(200);
        assertThat(count(reply.body(), "\"id\"")).isEqualTo(2);
    }

    @Test
    void invalidPageParametersAreBadRequest() {
        assertThat(send(GET, ARTICLES + "?page=-1", null, null).status()).isEqualTo(400);
        assertThat(send(GET, ARTICLES + "?size=0", null, null).status()).isEqualTo(400);
        assertThat(send(GET, ARTICLES + "?size=1000", null, null).status()).isEqualTo(400);
    }

    @Test
    void podcastListDoesNotCauseNPlusOne() {
        for (int i = 0; i < 5; i++) {
            createPodcast(newUserToken());
        }
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();

        Reply reply = send(GET, PODCASTS + "?size=100", null, null);

        assertThat(reply.status()).isEqualTo(200);
        assertThat(statistics.getPrepareStatementCount()).isLessThanOrEqualTo(3);
    }

    private void createPodcast(String token) {
        String json = "{\"title\":\"Podcast\",\"audioUrl\":\"http://a/b.mp3\",\"episodes\":["
                + "{\"title\":\"E1\",\"durationSeconds\":60},"
                + "{\"title\":\"E2\",\"durationSeconds\":120},"
                + "{\"title\":\"E3\",\"durationSeconds\":180}]}";
        assertSuccess(send(POST, PODCASTS, token, json));
    }

    private static int count(String text, String part) {
        int count = 0;
        for (int i = text.indexOf(part); i >= 0; i = text.indexOf(part, i + part.length())) {
            count++;
        }
        return count;
    }
}