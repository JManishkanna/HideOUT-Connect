package com.hideout.connect.api;

import com.hideout.connect.domain.UserAccount;
import com.hideout.connect.service.ChatService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@Validated
@RequestMapping("/api/v1/chat")
public class ChatController {
    private final ChatService chat;

    public ChatController(ChatService chat) {
        this.chat = chat;
    }

    @GetMapping("/messages")
    public java.util.List<ChatService.MessageView> messages(
            @AuthenticationPrincipal UserAccount user,
            @RequestParam(defaultValue = "50") @Min(1) @Max(100) int limit,
            @RequestParam(required = false) Instant after) {
        return chat.messages(user, limit, after);
    }

    @PostMapping("/messages")
    public ChatService.MessageView sendText(
            @AuthenticationPrincipal UserAccount user, @Valid @RequestBody TextMessageRequest request) {
        return chat.sendText(user, request.text());
    }

    @PostMapping(value = "/messages/voice", consumes = "multipart/form-data")
    public ChatService.MessageView sendVoice(
            @AuthenticationPrincipal UserAccount user,
            @RequestPart("file") MultipartFile file,
            @RequestParam @Min(1) @Max(180) int durationSeconds) {
        return chat.sendVoice(user, file, durationSeconds);
    }

    @GetMapping("/wallpaper")
    public ChatService.WallpaperView wallpaper(@AuthenticationPrincipal UserAccount user) {
        return chat.wallpaper(user);
    }

    @PutMapping(value = "/wallpaper", consumes = "multipart/form-data")
    public ChatService.WallpaperView updateWallpaper(
            @AuthenticationPrincipal UserAccount user, @RequestPart("file") MultipartFile file) {
        return chat.updateWallpaper(user, file);
    }

    @DeleteMapping("/wallpaper")
    public ChatService.WallpaperView clearWallpaper(@AuthenticationPrincipal UserAccount user) {
        return chat.clearWallpaper(user);
    }

    public record TextMessageRequest(@NotBlank @Size(max = 2000) String text) {}
}
