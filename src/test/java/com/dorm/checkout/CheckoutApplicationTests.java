package com.dorm.checkout;

import com.dorm.checkout.model.CheckOutApplication;
import com.dorm.checkout.model.Dorm;
import com.dorm.checkout.model.Room;
import com.dorm.checkout.model.enums.ApplStatus;
import com.dorm.checkout.model.enums.BedStatus;
import com.dorm.checkout.model.enums.ReturnReason;
import com.dorm.checkout.repository.MockDataRepository;
import com.dorm.checkout.service.ManagerReviewService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class CheckoutApplicationTests {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private MockDataRepository repository;

    @Autowired
    private ManagerReviewService reviewService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        repository.initData();
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    void contextLoads() {
        assertNotNull(repository);
        assertNotNull(reviewService);
        assertEquals(8, reviewService.getAllApplications().size());
    }

    @Test
    void dormRoomAndGateAccessBehavior() {
        Dorm dorm = new Dorm("D02", "第二女生宿舍");
        Room room201 = new Room("201");
        dorm.addRoom(room201);

        assertEquals(room201, dorm.getRoom("201"));
        assertNull(dorm.getRoom("999"));
        assertThrows(IllegalArgumentException.class, () -> dorm.addRoom(new Room("201")));
        assertThrows(IllegalArgumentException.class, () -> dorm.addRoom(null));

        assertTrue(dorm.updateGateAccess("S2001", true));
        assertFalse(dorm.updateGateAccess("s2001", true));
        assertTrue(dorm.hasGateAccess("S2001"));
        assertTrue(dorm.hasGateAccess("s2001"));
        assertTrue(dorm.getDormInfo().contains("D02"));

        assertTrue(dorm.updateGateAccess("s2001"));
        assertFalse(dorm.hasGateAccess("S2001"));
        assertFalse(dorm.updateGateAccess("S2001"));
        assertThrows(IllegalArgumentException.class, () -> dorm.updateGateAccess(" "));
    }

    @Test
    void normalCheckoutFlowReleasesBedAndRevokesGateAccess() {
        assertTrue(reviewService.hasStudentGateAccess("S1101"));

        CheckOutApplication passed = reviewService.passCheck("APP-001");
        assertEquals(ApplStatus.READY_TO_RETURN_KEY, passed.getApplicationStatus());
        assertTrue(reviewService.hasStudentGateAccess("S1101"));

        CheckOutApplication approved = reviewService.returnKey("APP-001", false);
        assertEquals(ApplStatus.APPROVED, approved.getApplicationStatus());
        assertNotNull(approved.getApplicationApprovedTime());
        assertFalse(approved.isKeyLost());
        assertEquals(BedStatus.AVAILABLE, approved.getBed().getBedStatus());
        assertNull(approved.getBed().getStudent());
        assertNull(approved.getStudent().getBed());
        assertFalse(reviewService.hasStudentGateAccess("S1101"));
    }

    @Test
    void onsiteCheckWithDamageMarksBedDamagedAndRevokesGateAccess() {
        CheckOutApplication req = reviewService.requireOnsiteCheck("APP-002", "書桌疑似破裂");
        assertEquals(ApplStatus.ONSITE_CHECK_REQUIRED, req.getApplicationStatus());

        assertThrows(IllegalArgumentException.class,
                () -> reviewService.submitOnsiteCheckResult("APP-002", true, List.of()));

        CheckOutApplication checked = reviewService.submitOnsiteCheckResult(
                "APP-002", true, List.of("/damage_evidence.jpg"));
        assertEquals(ApplStatus.READY_TO_RETURN_KEY, checked.getApplicationStatus());
        assertTrue(checked.isHasDamage());
        assertEquals(1, checked.getDamageEvidPhotoUrls().size());

        CheckOutApplication approved = reviewService.returnKey("APP-002", true);
        assertEquals(ApplStatus.APPROVED, approved.getApplicationStatus());
        assertTrue(approved.isKeyLost());
        assertEquals(BedStatus.DAMAGED, approved.getBed().getBedStatus());
        assertFalse(reviewService.hasStudentGateAccess("S1102"));
    }

    @Test
    void returnApplicationAndInvalidStateTransitions() {
        assertThrows(IllegalArgumentException.class,
                () -> reviewService.returnApplication("APP-003", List.of()));

        CheckOutApplication returned = reviewService.returnApplication(
                "APP-003", List.of(ReturnReason.FLOOR_NOT_CLEANED, ReturnReason.UNCLEAR_PHOTO));
        assertEquals(ApplStatus.RETURNED, returned.getApplicationStatus());
        assertEquals(2, returned.getReturnReasons().size());

        assertThrows(IllegalStateException.class, () -> reviewService.passCheck("APP-003"));
        assertThrows(IllegalStateException.class, () -> reviewService.returnKey("APP-001", false));
        assertThrows(NoSuchElementException.class, () -> reviewService.getApplicationById("APP-999"));
        assertThrows(NoSuchElementException.class, () -> reviewService.getApplicationsByStudentId("S9999"));
    }

    @Test
    void apiQueryAndCheckoutLifecycleEndpoints() throws Exception {
        mockMvc.perform(get("/api/manager/checkouts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(8));

        mockMvc.perform(get("/api/manager/checkouts").param("studentId", "S1101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].applicationID").value("APP-001"));

        mockMvc.perform(get("/api/manager/checkouts").param("studentId", "S9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());

        mockMvc.perform(get("/api/manager/checkouts/APP-007"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationStatus").value("READY_TO_RETURN_KEY"));

        mockMvc.perform(get("/api/manager/checkouts/gate-access/S1107"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasGateAccess").value(true));

        mockMvc.perform(post("/api/manager/checkouts/APP-007/return-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isKeyLost\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationStatus").value("APPROVED"))
                .andExpect(jsonPath("$.bed.bedStatus").value("AVAILABLE"));

        mockMvc.perform(get("/api/manager/checkouts/gate-access/S1107"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasGateAccess").value(false));

        mockMvc.perform(post("/api/manager/checkouts/APP-007/return-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isKeyLost\": false}"))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/manager/checkouts/dorm"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dormID").value("D01"))
                .andExpect(jsonPath("$.rooms.length()").value(2));
    }

    @Test
    void apiUploadValidationAcceptsImageAndRejectsNonImage() throws Exception {
        MockMultipartFile invalidFile = new MockMultipartFile(
                "file", "malware.exe", "application/octet-stream", "bad".getBytes());

        mockMvc.perform(multipart("/api/manager/checkouts/upload").file(invalidFile))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        MockMultipartFile validImage = new MockMultipartFile(
                "file", "evidence.png", "image/png", new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47});

        MvcResult result = mockMvc.perform(multipart("/api/manager/checkouts/upload").file(validImage))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").exists())
                .andReturn();

        String body = result.getResponse().getContentAsString();
        String urlPath = body.replaceAll(".*\"url\"\\s*:\\s*\"([^\"]+)\".*", "$1");
        String filename = urlPath.startsWith("/") ? urlPath.substring(1) : urlPath;
        Path uploadedFile = Paths.get("uploads").resolve(filename);
        assertTrue(Files.exists(uploadedFile));
        Files.deleteIfExists(uploadedFile);
    }

    @Test
    void apiEdgeCasesNullBodiesCaseInsensitiveGateAndCompactReviewerJson() throws Exception {
        mockMvc.perform(get("/api/manager/checkouts/gate-access/s1107"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasGateAccess").value(true));

        mockMvc.perform(post("/api/manager/checkouts/APP-003/return")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"returnReasons\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        mockMvc.perform(post("/api/manager/checkouts/APP-006/onsite-result")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"hasDamage\": true, \"evidPhotoUrls\": [\"\", null]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        MockMultipartFile illegalNameFile = new MockMultipartFile(
                "file", "bad*name?.png", "image/png", new byte[]{1, 2, 3});
        mockMvc.perform(multipart("/api/manager/checkouts/upload").file(illegalNameFile))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        mockMvc.perform(get("/api/manager/checkouts/APP-007"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewer.dorm.dormID").value("D01"))
                .andExpect(jsonPath("$.reviewer.dorm.rooms").doesNotExist())
                .andExpect(jsonPath("$.reviewer.dorm.authorizedStudentIDs").doesNotExist());
    }
}
