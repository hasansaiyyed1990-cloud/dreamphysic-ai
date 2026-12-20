package com.fitforge.workout;

import com.fitforge.ai.AiDtos;
import com.fitforge.ai.GeminiService;
import com.fitforge.cardio.CardioAiQuota;
import com.fitforge.common.ApiResponse;
import com.fitforge.common.ImageUploadValidator;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Locale;
import java.util.Map;

/**
 * AI gym machine scanner: photo upload (multipart), JSON base64 image, or text-only machine name.
 * Blurry or unrecognized photos return 200 with recognized=false and an empty exercise list.
 */
@RestController
@RequestMapping({"/api/workout", "/api/workouts"})
public class MachineScanController {
    private final GeminiService gemini;
    private final CardioAiQuota quota;

    public MachineScanController(GeminiService gemini, CardioAiQuota quota) {
        this.gemini = gemini;
        this.quota = quota;
    }

    @PostMapping(value = "/scan-machine", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<AiDtos.MachineScanResult> scanUpload(
            Authentication a,
            @RequestParam(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "image", required = false) MultipartFile image,
            @RequestParam(required = false) String notes,
            @RequestParam(required = false) String machineName) {
        String email = a.getName();
        quota.enforce(email);
        MultipartFile upload = file != null && !file.isEmpty() ? file : image;
        if (upload == null || upload.isEmpty()) {
            return textOnly(notes, machineName);
        }
        if (upload.getSize() > ImageUploadValidator.MAX_IMAGE_BYTES) {
            throw new IllegalArgumentException("Image too large (max 25 MB)");
        }
        String mime = upload.getContentType() == null ? "image/jpeg" : upload.getContentType();
        if (!mime.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new IllegalArgumentException("Only image uploads are supported");
        }
        byte[] bytes;
        try {
            bytes = upload.getBytes();
        } catch (Exception e) {
            throw new IllegalArgumentException("Could not read the image");
        }
        try {
            String verified = ImageUploadValidator.verifiedImageMime(bytes);
            if (verified == null) throw new IllegalArgumentException("Only valid JPEG, PNG, or WebP images are accepted");
            return ApiResponse.ok("Machine scan complete", gemini.scanMachine(bytes, verified, notes, machineName));
        } finally {
            java.util.Arrays.fill(bytes, (byte) 0);
        }
    }

    @PostMapping(value = "/scan-machine", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<AiDtos.MachineScanResult> scanJson(Authentication a, @RequestBody Map<String, Object> body) {
        String email = a.getName();
        quota.enforce(email);
        String base64 = body == null ? null : stringValue(body.get("imageBase64"));
        String mimeType = body == null ? null : stringValue(body.get("mimeType"));
        String notes = body == null ? null : stringValue(body.get("notes"));
        String machineName = body == null ? null : stringValue(body.get("machineName"));
        if (base64 == null || base64.isBlank()) {
            return textOnly(notes, machineName);
        }
        byte[] bytes = ImageUploadValidator.decodeAndValidateBase64(base64, mimeType);
        try {
            String verified = ImageUploadValidator.verifiedImageMime(bytes);
            return ApiResponse.ok("Machine scan complete", gemini.scanMachine(bytes, verified, notes, machineName));
        } finally {
            java.util.Arrays.fill(bytes, (byte) 0);
        }
    }

    private ApiResponse<AiDtos.MachineScanResult> textOnly(String notes, String machineName) {
        String name = machineName == null ? "" : machineName.trim();
        if (name.isBlank()) {
            throw new IllegalArgumentException("Photo ya machine ka naam chahiye");
        }
        return ApiResponse.ok("Machine scan complete", gemini.scanMachine(null, null, notes, name));
    }

    private static String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
