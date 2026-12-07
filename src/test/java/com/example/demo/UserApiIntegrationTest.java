package com.example.demo;

import com.example.demo.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UserApiIntegrationTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private UserRepository userRepository;

    private String username;

    @BeforeEach
    void setUp() {
        username = "u" + System.currentTimeMillis()
                + UUID.randomUUID().toString().substring(0, 4);
    }

    @AfterEach
    void tearDown() {
        userRepository.findAll().stream()
                .filter(user -> username.equals(user.getUsername()))
                .forEach(userRepository::delete);
    }

    @Test
    void fullCrudLifecycleWorks() throws Exception {
        String body = mapper.writeValueAsString(Map.of(
                "username", username,
                "email", "test@example.com",
                "age", 30));

        ResponseEntity<String> created = restTemplate.postForEntity(
                "/api/users", json(body), String.class);
        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        JsonNode createdJson = mapper.readTree(created.getBody());
        assertEquals(0, createdJson.get("code").asInt());
        long id = createdJson.get("data").get("id").asLong();
        assertTrue(id > 0);

        ResponseEntity<String> found = restTemplate.getForEntity("/api/users/" + id, String.class);
        assertEquals(HttpStatus.OK, found.getStatusCode());
        assertEquals(username, mapper.readTree(found.getBody()).get("data").get("username").asText());

        ResponseEntity<String> list = restTemplate.getForEntity("/api/users", String.class);
        assertTrue(mapper.readTree(list.getBody()).get("data").toString().contains("\"id\":" + id));

        ResponseEntity<Void> deleted = restTemplate.exchange(
                "/api/users/" + id, org.springframework.http.HttpMethod.DELETE,
                null, Void.class);
        assertEquals(HttpStatus.NO_CONTENT, deleted.getStatusCode());

        ResponseEntity<String> missing = restTemplate.getForEntity("/api/users/" + id, String.class);
        assertEquals(HttpStatus.NOT_FOUND, missing.getStatusCode());
        assertEquals(404, mapper.readTree(missing.getBody()).get("code").asInt());
    }

    @Test
    void invalidPayloadIsRejectedWithFieldDetails() throws Exception {
        String body = mapper.writeValueAsString(Map.of(
                "username", "", "email", "bad-email", "age", 200));

        ResponseEntity<String> response = restTemplate.postForEntity(
                "/api/users", json(body), String.class);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        JsonNode json = mapper.readTree(response.getBody());
        assertNotNull(json.get("data").get("username"));
        assertNotNull(json.get("data").get("email"));
        assertNotNull(json.get("data").get("age"));
    }

    @Test
    void actuatorHealthIsUp() throws Exception {
        ResponseEntity<String> response = restTemplate.getForEntity("/actuator/health", String.class);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("UP", mapper.readTree(response.getBody()).get("status").asText());
    }

    private HttpEntity<String> json(String body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(body, headers);
    }
}
