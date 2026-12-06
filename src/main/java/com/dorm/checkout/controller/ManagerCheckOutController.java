package com.dorm.checkout.controller;

import com.dorm.checkout.model.CheckOutApplication;
import com.dorm.checkout.model.enums.ReturnReason;
import com.dorm.checkout.service.ManagerReviewService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile; 
import java.nio.file.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/manager/checkouts")
@CrossOrigin(origins = "*")
public class ManagerCheckOutController {

    private final ManagerReviewService reviewService;

    public ManagerCheckOutController(ManagerReviewService reviewService) {
        this.reviewService = reviewService;
    }

    // 1. 取得所有退宿申請單
    @GetMapping
    public List<CheckOutApplication> getAllApplications() {
        return reviewService.getAllApplications();
    }

    // 2. 初審通過 (PENDING -> READY_TO_RETURN_KEY)
    @PostMapping("/{id}/pass")
    public ResponseEntity<?> passCheck(@PathVariable String id) {
        try {
            return ResponseEntity.ok(reviewService.passCheck(id));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // 3. 退回申請 (PENDING -> RETURNED)
    // Request Body: { "returnReasons": ["FLOOR_NOT_CLEANED", "UNCLEAR_PHOTO"] }
    @PostMapping("/{id}/return")
    public ResponseEntity<?> returnApplication(@PathVariable String id, @RequestBody Map<String, List<String>> body) {
        try {
            List<String> reasonStrs = body.getOrDefault("returnReasons", List.of());
            List<ReturnReason> reasons = reasonStrs.stream()
                    .map(ReturnReason::valueOf)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(reviewService.returnApplication(id, reasons));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // 4. 要求現場檢查 (PENDING -> ONSITE_CHECK_REQUIRED)
    // Request Body: { "note": "現場檢查備註" }
    @PostMapping("/{id}/onsite-require")
    public ResponseEntity<?> requireOnsiteCheck(@PathVariable String id, @RequestBody Map<String, String> body) {
        try {
            String note = body.getOrDefault("note", "");
            return ResponseEntity.ok(reviewService.requireOnsiteCheck(id, note));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // 5. 送出現場檢查結果 (ONSITE_CHECK_REQUIRED -> READY_TO_RETURN_KEY)
    // Request Body: { "hasDamage": true, "evidPhotoUrls": ["https://..."] }
    @PostMapping("/{id}/onsite-result")
    @SuppressWarnings("unchecked")
    public ResponseEntity<?> submitOnsiteResult(@PathVariable String id, @RequestBody Map<String, Object> body) {
        try {
            boolean hasDamage = Boolean.TRUE.equals(body.get("hasDamage"));
            List<String> urls = (List<String>) body.getOrDefault("evidPhotoUrls", List.of());
            return ResponseEntity.ok(reviewService.submitOnsiteCheckResult(id, hasDamage, urls));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // 6. 歸還鑰匙並結案 (READY_TO_RETURN_KEY -> APPROVED)
    // Request Body: { "isKeyLost": false }
    @PostMapping("/{id}/return-key")
    public ResponseEntity<?> returnKey(@PathVariable String id, @RequestBody Map<String, Boolean> body) {
        try {
            boolean isKeyLost = Boolean.TRUE.equals(body.get("isKeyLost"));
            return ResponseEntity.ok(reviewService.returnKey(id, isKeyLost));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/upload")
    public ResponseEntity<?> uploadPhoto(@RequestParam("file") MultipartFile file) {
        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "請選擇檔案"));
            }
            // 在專案根目錄建立 uploads 資料夾
            Path uploadDir = Paths.get("uploads");
            if (!Files.exists(uploadDir)) {
                Files.createDirectories(uploadDir);
            }
            // 產生不重複的檔名，例如 1733456789_photo.jpg
            String filename = System.currentTimeMillis() + "_" + file.getOriginalFilename();
            Path filePath = uploadDir.resolve(filename);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            // 回傳可以直接塞進 damageEvidPhotoUrls 的網址路徑
            return ResponseEntity.ok(Map.of("url", "/" + filename));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", "上傳失敗：" + e.getMessage()));
        }
    }
}
