package chillroom.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.jpa.properties.hibernate.generate_statistics=true")
public abstract class IntegrationTestBase {

    protected static final String REGISTER = "/api/auth/register";
    protected static final String LOGIN = "/api/auth/login";
    protected static final String ARTICLES = "/api/articles";
    protected static final String VIEWS = "/api/articles/%d/views";
    protected static final String RATING = "/api/rating/article";
    protected static final String ARTICLE_JSON = "{\"title\":\"Title\",\"text\":\"Content\"}";

    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");
    static final GenericContainer<?> REDIS = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

    static {
        POSTGRES.start();
        REDIS.start();
    }

    @DynamicPropertySource
    static void containerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
    }

    @Value("${local.server.port}")
    private int port;

    protected record Reply(int status, String body) {
    }

    protected Reply send(HttpMethod method, String path, String token, String json) {
        RestClient client = RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .defaultStatusHandler(HttpStatusCode::isError, (request, response) -> {
                })
                .build();
        RestClient.RequestBodySpec spec = client.method(method)
                .uri(path)
                .contentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            spec.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        if (json != null) {
            spec.body(json);
        }
        ResponseEntity<String> response = spec.retrieve().toEntity(String.class);
        return new Reply(response.getStatusCode().value(), response.getBody());
    }

    protected Reply register(String username, String password) {
        return send(HttpMethod.POST, REGISTER, null, credentials(username, password));
    }

    protected Reply login(String username, String password) {
        return send(HttpMethod.POST, LOGIN, null, credentials(username, password));
    }

    protected String newUserToken() {
        String username = "user" + System.nanoTime();
        register(username, "1234");
        Reply reply = login(username, "1234");
        Matcher matcher = Pattern.compile("\"(?:token|accessToken)\"\\s*:\\s*\"([^\"]+)\"").matcher(reply.body());
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }

    protected long createArticle(String token) {
        Reply reply = send(HttpMethod.POST, ARTICLES, token, ARTICLE_JSON);
        assertSuccess(reply);
        Matcher matcher = Pattern.compile("\"id\"\\s*:\\s*(\\d+)").matcher(reply.body());
        assertThat(matcher.find()).isTrue();
        return Long.parseLong(matcher.group(1));
    }

    protected long views(long articleId) {
        Reply reply = send(HttpMethod.GET, VIEWS.formatted(articleId), null, null);
        Matcher matcher = Pattern.compile("\"views\"\\s*:\\s*(\\d+)").matcher(reply.body());
        assertThat(matcher.find()).isTrue();
        return Long.parseLong(matcher.group(1));
    }

    protected void pauseRedis() {
        REDIS.getDockerClient().pauseContainerCmd(REDIS.getContainerId()).exec();
    }

    protected void unpauseRedis() {
        REDIS.getDockerClient().unpauseContainerCmd(REDIS.getContainerId()).exec();
    }

    protected static void assertSuccess(Reply reply) {
        assertThat(reply.status()).isBetween(200, 299);
    }

    private static String credentials(String username, String password) {
        return "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}";
    }
}