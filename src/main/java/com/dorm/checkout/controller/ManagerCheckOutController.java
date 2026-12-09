package com.dorm.checkout.controller;

import com.dorm.checkout.model.Dorm;
import com.dorm.checkout.model.enums.ReturnReason;
import com.dorm.checkout.service.ManagerReviewService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.*;

@RestController
@RequestMapping("/api/manager/checkouts")
@CrossOrigin(origins = "*")
public class ManagerCheckOutController {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".jpg", ".jpeg", ".png", ".gif", ".webp");

    private final ManagerReviewService reviewService;

    public ManagerCheckOutController(ManagerReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping
    public ResponseEntity<?> getAllApplications(@RequestParam(required = false) String studentId) {
        try {
            if (studentId != null && !studentId.isBlank()) {
                return ResponseEntity.ok(reviewService.getApplicationsByStudentId(studentId));
            }
            return ResponseEntity.ok(reviewService.getAllApplications());
        } catch (Exception e) {
            return handleError(e);
        }
    }

    @GetMapping("/dorm")
    public ResponseEntity<?> getDormInfo() {
        Dorm dorm = reviewService.getDefaultDorm();
        if (dorm == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "查無宿舍資料"));
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("dormID", dorm.getDormID());
        result.put("dormName", dorm.getDormName());
        result.put("dormInfo", dorm.getDormInfo());
        result.put("authorizedStudentIDs", dorm.getAuthorizedStudentIDs());
        result.put("rooms", dorm.getRooms());
        return ResponseEntity.ok(result);
    }

    @GetMapping("/gate-access/{studentId}")
    public ResponseEntity<?> checkGateAccess(@PathVariable String studentId) {
        Dorm dorm = reviewService.getDefaultDorm();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("studentId", studentId);
        result.put("dormID", dorm != null ? dorm.getDormID() : null);
        result.put("dormName", dorm != null ? dorm.getDormName() : null);
        result.put("hasGateAccess", reviewService.hasStudentGateAccess(studentId));
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getApplicationById(@PathVariable String id) {
        try {
            return ResponseEntity.ok(reviewService.getApplicationById(id));
        } catch (Exception e) {
            return handleError(e);
        }
    }

    @PostMapping("/{id}/pass")
    public ResponseEntity<?> passCheck(@PathVariable String id) {
        try {
            return ResponseEntity.ok(reviewService.passCheck(id));
        } catch (Exception e) {
            return handleError(e);
        }
    }

    @PostMapping("/{id}/return")
    public ResponseEntity<?> returnApplication(
            @PathVariable String id,
            @RequestBody(required = false) Map<String, List<String>> body) {
        try {
            List<String> reasonStrs = (body != null && body.get("returnReasons") != null)
                    ? body.get("returnReasons")
                    : List.of();
            List<ReturnReason> reasons = new ArrayList<>();
            for (String reasonStr : reasonStrs) {
                if (reasonStr == null || reasonStr.isBlank()) {
                    throw new IllegalArgumentException("退回原因不可包含空值");
                }
                reasons.add(ReturnReason.valueOf(reasonStr.trim()));
            }
            return ResponseEntity.ok(reviewService.returnApplication(id, reasons));
        } catch (Exception e) {
            return handleError(e);
        }
    }

    @PostMapping("/{id}/onsite-require")
    public ResponseEntity<?> requireOnsiteCheck(
            @PathVariable String id,
            @RequestBody(required = false) Map<String, String> body) {
        try {
            String note = (body != null && body.get("note") != null) ? body.get("note") : "";
            return ResponseEntity.ok(reviewService.requireOnsiteCheck(id, note));
        } catch (Exception e) {
            return handleError(e);
        }
    }

    @PostMapping("/{id}/onsite-result")
    public ResponseEntity<?> submitOnsiteResult(
            @PathVariable String id,
            @RequestBody(required = false) Map<String, Object> body) {
        try {
            boolean hasDamage = body != null && Boolean.TRUE.equals(body.get("hasDamage"));
            List<String> urls = new ArrayList<>();
            if (body != null && body.get("evidPhotoUrls") instanceof List<?> rawList) {
                for (Object item : rawList) {
                    if (item instanceof String str && !str.isBlank()) {
                        urls.add(str.trim());
                    }
                }
            }
            return ResponseEntity.ok(reviewService.submitOnsiteCheckResult(id, hasDamage, urls));
        } catch (Exception e) {
            return handleError(e);
        }
    }

    @PostMapping("/{id}/return-key")
    public ResponseEntity<?> returnKey(
            @PathVariable String id,
            @RequestBody(required = false) Map<String, Boolean> body) {
        try {
            boolean isKeyLost = body != null && Boolean.TRUE.equals(body.get("isKeyLost"));
            return ResponseEntity.ok(reviewService.returnKey(id, isKeyLost));
        } catch (Exception e) {
            return handleError(e);
        }
    }

    @PostMapping("/upload")
    public ResponseEntity<?> uploadPhoto(@RequestParam("file") MultipartFile file) {
        try {
            if (file == null || file.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "請選擇檔案"));
            }

            String originalName = file.getOriginalFilename();
            String safeBaseName;
            try {
                safeBaseName = (originalName != null)
                        ? Paths.get(originalName).getFileName().toString()
                        : "";
            } catch (InvalidPathException ex) {
                return ResponseEntity.badRequest().body(Map.of("error", "檔案名稱包含不合法字元"));
            }
            String lowerName = safeBaseName.toLowerCase(Locale.ROOT);
            String extension = "";
            int dotIndex = lowerName.lastIndexOf('.');
            if (dotIndex >= 0) {
                extension = lowerName.substring(dotIndex);
            }

            String contentType = file.getContentType();
            boolean validExtension = ALLOWED_EXTENSIONS.contains(extension);
            boolean validContentType = contentType == null || contentType.toLowerCase(Locale.ROOT).startsWith("image/");
            if (!validExtension || !validContentType) {
                return ResponseEntity.badRequest().body(Map.of("error", "僅允許上傳圖片格式（jpg、jpeg、png、gif、webp）"));
            }

            Path uploadDir = Paths.get("uploads").toAbsolutePath().normalize();
            if (!Files.exists(uploadDir)) {
                Files.createDirectories(uploadDir);
            }

            String cleanName = safeBaseName.replaceAll("[^a-zA-Z0-9._-]", "_");
            String filename = System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 8) + "_" + cleanName;
            Path filePath = uploadDir.resolve(filename).normalize();
            if (!filePath.startsWith(uploadDir)) {
                return ResponseEntity.badRequest().body(Map.of("error", "不合法的檔案名稱"));
            }

            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, filePath, StandardCopyOption.REPLACE_EXISTING);
            }
            return ResponseEntity.ok(Map.of("url", "/" + filename));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", "上傳失敗：" + e.getMessage()));
        }
    }

    private ResponseEntity<Map<String, String>> handleError(Exception e) {
        String message = (e.getMessage() != null && !e.getMessage().isBlank()) ? e.getMessage() : "請求處理失敗";
        if (e instanceof NoSuchElementException) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", message));
        }
        if (e instanceof IllegalStateException) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", message));
        }
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }
}
