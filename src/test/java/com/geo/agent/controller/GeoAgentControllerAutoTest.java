package com.geo.agent.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Map;
import java.util.Objects;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;

/**
 * GEO Agent API 自动化测试
 */
@SuppressWarnings({"rawtypes", "null"})
@Tag("api")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {
        "langchain4j.doubao.api-key=test-key",
        "langchain4j.doubao.endpoint=https://test.com",
        "langchain4j.doubao.model-name=test"
})
public class GeoAgentControllerAutoTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    private String baseUrl;
    private HttpHeaders jsonHeaders;

    @BeforeEach
    void setUp() {
        baseUrl = "http://localhost:" + port + "/api/geo";
        jsonHeaders = new HttpHeaders();
        jsonHeaders.setContentType(MediaType.APPLICATION_JSON);
    }

    // ==================== Chat API ====================

    @Test
    void testChat_success() {
        String url = baseUrl + "/chat";
        String requestBody = "{\"sessionId\":\"test001\",\"message\":\"产品名=X学习机\"}";

        ResponseEntity<Map> response = restTemplate.postForEntity(
                url,
                new HttpEntity<>(requestBody, jsonHeaders),
                Map.class
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(0, Objects.requireNonNull(response.getBody()).get("code"));
    }

    @Test
    void testChat_emptyMessage() {
        String url = baseUrl + "/chat";
        String requestBody = "{\"message\":\"\"}";

        ResponseEntity<Map> response = restTemplate.postForEntity(
                url,
                new HttpEntity<>(requestBody, jsonHeaders),
                Map.class
        );

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    // ==================== Analyze API ====================

    @Test
    void testAnalyze_success() {
        String url = baseUrl + "/analyze";
        String requestBody = """
                {
                  "sessionId": "test001",
                  "product": {
                    "name": "X学习机",
                    "category": "教育硬件",
                    "positioning": "AI学习",
                    "targetUsers": "家长",
                    "content": "测试内容"
                  },
                  "content": "测试内容"
                }
                """;

        ResponseEntity<Map> response = restTemplate.postForEntity(
                url,
                new HttpEntity<>(requestBody, jsonHeaders),
                Map.class
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(0, Objects.requireNonNull(response.getBody()).get("code"));
    }

    // ==================== Optimize API ====================

    @Test
    void testOptimize_withPlatforms() {
        String url = baseUrl + "/optimize";
        String requestBody = """
                {
                  "sessionId": "test001",
                  "report": {
                    "overallScore": 80,
                    "keyProblems": ["问题1"],
                    "quickWins": ["优化点1"]
                  },
                  "platforms": ["Perplexity", "ChatGPT"]
                }
                """;

        ResponseEntity<Map> response = restTemplate.postForEntity(
                url,
                new HttpEntity<>(requestBody, jsonHeaders),
                Map.class
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(0, Objects.requireNonNull(response.getBody()).get("code"));
    }

    @Test
    void testOptimize_withoutPlatforms() {
        String url = baseUrl + "/optimize";
        String requestBody = """
                {
                  "sessionId": "test001",
                  "report": {
                    "overallScore": 80,
                    "keyProblems": ["问题1"],
                    "quickWins": ["优化点1"]
                  }
                }
                """;

        ResponseEntity<Map> response = restTemplate.postForEntity(
                url,
                new HttpEntity<>(requestBody, jsonHeaders),
                Map.class
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(0, Objects.requireNonNull(response.getBody()).get("code"));
    }

    // ==================== Session API ====================

    @Test
    void testGetSession_returnsEmptySnapshotWhenNeverPersisted() {
        String url = baseUrl + "/session/notexist123";

        ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(0, Objects.requireNonNull(response.getBody()).get("code"));
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        assertNotNull(data);
        assertEquals("notexist123", data.get("sessionId"));
    }

    // ==================== Report API ====================

    @Test
    void testExportReport_notFound() {
        String url = baseUrl + "/report/notexist123";

        ResponseEntity<Map> response = restTemplate.postForEntity(
                url,
                null,
                Map.class
        );

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

}
