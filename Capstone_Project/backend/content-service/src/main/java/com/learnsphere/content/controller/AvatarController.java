package com.learnsphere.content.controller;

import com.learnsphere.content.dto.response.AvatarUploadResponse;
import com.learnsphere.content.service.AvatarService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.concurrent.TimeUnit;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/content")
@Tag(name = "Content Avatars", description = "Authorized profile picture upload and public streaming")
public class AvatarController {

    private final AvatarService avatarService;

    public AvatarController(AvatarService avatarService) {
        this.avatarService = avatarService;
    }

    @PostMapping(value = "/avatars/me", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload profile picture for the authenticated user")
    public ResponseEntity<AvatarUploadResponse> uploadMyAvatar(
            Authentication authentication,
            @RequestParam("file") MultipartFile file
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(avatarService.uploadAvatar(authentication.getName(), file));
    }

    @GetMapping("/public/avatars/{assetId}")
    @Operation(summary = "Stream a public user avatar image")
    public ResponseEntity<InputStreamResource> getPublicAvatar(@PathVariable String assetId) {
        AvatarService.AvatarStream avatar = avatarService.openAvatar(assetId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(avatar.contentType()))
                .contentLength(avatar.sizeBytes())
                .cacheControl(CacheControl.maxAge(24, TimeUnit.HOURS).cachePublic())
                .body(new InputStreamResource(avatar.stream()));
    }
}
