package com.trindade.wallet.web;

import com.trindade.wallet.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/** Drives the real HTTP API, and exports the OpenAPI contract for the docs site. */
@IntegrationTest
class ApiIntegrationTest {

    private static final Pattern ID = Pattern.compile("\"id\":\"([0-9a-f-]{36})\"");

    @Autowired Environment environment;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void openDepositTransferAndReplay() throws Exception {
        String maria = id(post("/api/v1/accounts", null, account("Maria Souza", "39053344705", "maria@example.com", "PERSONAL"), 201));
        String loja = id(post("/api/v1/accounts", null, account("Café da Praia", "11222333000181", "cafe@example.com", "MERCHANT"), 201));

        post("/api/v1/deposits", UUID.randomUUID().toString(),
                "{\"accountId\":\"" + maria + "\",\"amount\":100.00}", 201);

        String key = UUID.randomUUID().toString();
        String body = "{\"payerId\":\"" + maria + "\",\"payeeId\":\"" + loja + "\",\"amount\":25.50}";
        HttpResponse<String> first = send(post("/api/v1/transfers", key, body));
        HttpResponse<String> retry = send(post("/api/v1/transfers", key, body));

        assertThat(first.statusCode()).isEqualTo(201);
        assertThat(first.headers().firstValue("Location")).isPresent();
        assertThat(retry.statusCode()).isEqualTo(200);
        assertThat(retry.headers().firstValue("Idempotent-Replayed")).hasValue("true");
        assertThat(id(retry.body())).isEqualTo(id(first.body()));

        assertThat(send(get("/api/v1/accounts/" + maria)).body()).contains("\"balance\":74.5");
        assertThat(send(get("/api/v1/accounts/" + maria + "/statement")).body())
                .contains("\"amount\":-25.5", "\"balanceAfter\":74.5", "\"totalElements\":2");
    }

    @Test
    void errorsAreProblemDetailsWithAStableCode() throws Exception {
        String merchant = id(post("/api/v1/accounts", null, account("Loja", "11444777000161", "loja@example.com", "MERCHANT"), 201));
        String person = id(post("/api/v1/accounts", null, account("João", "52998224725", "joao@example.com", "PERSONAL"), 201));

        HttpResponse<String> missingKey = send(post("/api/v1/transfers", null,
                "{\"payerId\":\"" + person + "\",\"payeeId\":\"" + merchant + "\",\"amount\":1}"));
        assertThat(missingKey.statusCode()).isEqualTo(400);
        assertThat(missingKey.headers().firstValue("Content-Type")).hasValueSatisfying(
                type -> assertThat(type).startsWith("application/problem+json"));

        HttpResponse<String> merchantSends = send(post("/api/v1/transfers", UUID.randomUUID().toString(),
                "{\"payerId\":\"" + merchant + "\",\"payeeId\":\"" + person + "\",\"amount\":1}"));
        assertThat(merchantSends.statusCode()).isEqualTo(422);
        assertThat(merchantSends.body()).contains("\"code\":\"MERCHANT_CANNOT_SEND\"");

        HttpResponse<String> duplicate = send(post("/api/v1/accounts", null,
                account("Outra", "52998224725", "outra@example.com", "PERSONAL")));
        assertThat(duplicate.statusCode()).isEqualTo(409);
        assertThat(duplicate.body()).contains("\"code\":\"DOCUMENT_IN_USE\"");

        assertThat(send(get("/api/v1/accounts/" + UUID.randomUUID())).statusCode()).isEqualTo(404);
    }

    @Test
    void exportsTheOpenApiContract() throws Exception {
        HttpResponse<String> response = send(get("/v3/api-docs"));

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"/api/v1/transfers\"", "Idempotency-Key", "Double-entry ledger");

        Path out = Path.of("target", "openapi", "openapi.json");
        Files.createDirectories(out.getParent());
        Files.writeString(out, response.body());
    }

    private static String account(String name, String document, String email, String type) {
        return "{\"holderName\":\"" + name + "\",\"document\":\"" + document + "\",\"email\":\"" + email
                + "\",\"type\":\"" + type + "\"}";
    }

    private String post(String path, String key, String json, int expectedStatus) throws Exception {
        HttpResponse<String> response = send(post(path, key, json));
        assertThat(response.statusCode()).as(response.body()).isEqualTo(expectedStatus);
        return response.body();
    }

    private HttpRequest post(String path, String key, String json) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri(path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json));
        if (key != null) {
            builder.header("Idempotency-Key", key);
        }
        return builder.build();
    }

    private HttpRequest get(String path) {
        return HttpRequest.newBuilder(uri(path)).GET().build();
    }

    private HttpResponse<String> send(HttpRequest request) throws Exception {
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + environment.getRequiredProperty("local.server.port") + path);
    }

    private static String id(String json) {
        Matcher matcher = ID.matcher(json);
        assertThat(matcher.find()).as(json).isTrue();
        return matcher.group(1);
    }
}
