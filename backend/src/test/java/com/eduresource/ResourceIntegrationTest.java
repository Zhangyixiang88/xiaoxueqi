package com.eduresource;

import com.eduresource.model.dto.LoginRequest;
import com.eduresource.model.dto.RegisterRequest;
import com.eduresource.model.entity.Resource;
import com.eduresource.model.enums.ResourceStatus;
import com.eduresource.model.enums.UserRole;
import com.eduresource.repository.ResourceRepository;
import com.eduresource.security.JwtTokenProvider;
import com.eduresource.service.FileProcessService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("Resource Integration Tests — Full Workflow")
class ResourceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private ResourceRepository resourceRepository;

    @MockBean
    private FileProcessService fileProcessService;

    private static String userToken;
    private static Long userId;
    private static Long resourceId;
    private static final String TEST_USERNAME = "intresourceuser";
    private static final String TEST_PASSWORD = "Resource1!";

    @BeforeAll
    static void setupOnce(@Autowired MockMvc mockMvc,
                          @Autowired ObjectMapper objectMapper) throws Exception {
        // Register a user
        RegisterRequest registerRequest = RegisterRequest.builder()
                .username(TEST_USERNAME)
                .password(TEST_PASSWORD)
                .nickname("Resource Tester")
                .email("intresource@example.com")
                .role("STUDENT")
                .build();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)));

        // Login
        LoginRequest loginRequest = new LoginRequest(TEST_USERNAME, TEST_PASSWORD);
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        userToken = json.get("data").get("token").asText();
        userId = json.get("data").get("userId").asLong();
    }

    @Test
    @Order(1)
    @DisplayName("Full resource workflow: upload → submit → update statuses → list")
    @Transactional
    @Rollback
    void testUploadToListToReview() throws Exception {
        // Mock FileProcessService for upload
        Map<String, Object> fileInfo = Map.of(
                "path", "resources/2025/test-file.pdf",
                "size", 1024L,
                "type", "pdf",
                "originalName", "test.pdf"
        );
        when(fileProcessService.uploadFile(any(), eq("resources"))).thenReturn(fileInfo);
        when(fileProcessService.getFileUrl(anyString()))
                .thenReturn("http://localhost:8012/onlinePreview?url=test");

        // 1. Upload resource → DRAFT
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.pdf", "application/pdf", "test content".getBytes());

        MvcResult uploadResult = mockMvc.perform(multipart("/api/resources/upload")
                        .file(file)
                        .param("title", "Integration Test Resource")
                        .param("description", "A resource for integration testing")
                        .param("categoryId", "1")
                        .param("majorCategory", "COMPUTER_SCIENCE")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.title").value("Integration Test Resource"))
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andExpect(jsonPath("$.data.id").isNumber())
                .andReturn();

        JsonNode uploadJson = objectMapper.readTree(uploadResult.getResponse().getContentAsString());
        resourceId = uploadJson.get("data").get("id").asLong();
        assertNotNull(resourceId);

        // Verify DRAFT in DB
        Resource saved = resourceRepository.findById(resourceId).orElseThrow();
        assertEquals(ResourceStatus.DRAFT, saved.getStatus());

        // 2. Submit for review → PENDING_REVIEW via API
        mockMvc.perform(post("/api/resources/" + resourceId + "/submit")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        // Verify PENDING_REVIEW in DB
        Resource submitted = resourceRepository.findById(resourceId).orElseThrow();
        assertEquals(ResourceStatus.PENDING_REVIEW, submitted.getStatus());

        // 3. Simulate review workflow via direct DB access
        submitted.setStatus(ResourceStatus.UNDER_REVIEW);
        submitted.setReviewerId(userId);
        resourceRepository.save(submitted);

        Resource underReview = resourceRepository.findById(resourceId).orElseThrow();
        underReview.setStatus(ResourceStatus.APPROVED);
        resourceRepository.save(underReview);

        Resource approved = resourceRepository.findById(resourceId).orElseThrow();
        approved.setStatus(ResourceStatus.PUBLISHED);
        resourceRepository.save(approved);

        // 4. List public resources → should include published resource
        mockMvc.perform(get("/api/resources")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.content").isArray());

        // 5. Get resource by ID
        mockMvc.perform(get("/api/resources/" + resourceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.title").value("Integration Test Resource"))
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"));
    }

    @Test
    @Order(2)
    @DisplayName("Upload without auth should fail with 401/403")
    void testUploadWithoutAuth() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.pdf", "application/pdf", "test".getBytes());

        mockMvc.perform(multipart("/api/resources/upload")
                        .file(file)
                        .param("title", "Unauthenticated Upload")
                        .param("description", "Should fail")
                        .param("categoryId", "1")
                        .param("majorCategory", "COMPUTER_SCIENCE"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    @Order(3)
    @DisplayName("Get my resources with token")
    void testGetMyResources() throws Exception {
        mockMvc.perform(get("/api/resources/my")
                        .param("page", "0")
                        .param("size", "20")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.content").isArray());
    }
}
