package com.hideout.connect.service;

import com.hideout.connect.domain.ChatMessage;
import com.hideout.connect.domain.Conversation;
import com.hideout.connect.domain.Couple;
import com.hideout.connect.domain.MediaAsset;
import com.hideout.connect.domain.UserAccount;
import com.hideout.connect.repository.ChatMessageRepository;
import com.hideout.connect.repository.ConversationRepository;
import com.hideout.connect.repository.CoupleRepository;
import com.hideout.connect.repository.UserAccountRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ChatService {
    private final CoupleAuthorizationService authorization;
    private final CoupleRepository couples;
    private final ConversationRepository conversations;
    private final ChatMessageRepository messages;
    private final UserAccountRepository users;
    private final MediaService media;

    public ChatService(CoupleAuthorizationService authorization, CoupleRepository couples,
            ConversationRepository conversations, ChatMessageRepository messages,
            UserAccountRepository users, MediaService media) {
        this.authorization = authorization;
        this.couples = couples;
        this.conversations = conversations;
        this.messages = messages;
        this.users = users;
        this.media = media;
    }

    @Transactional(readOnly = true)
    public List<MessageView> messages(UserAccount user, int requestedLimit, Instant after) {
        UUID coupleId = authorization.requireCouple(user).getId();
        Conversation conversation = conversationFor(coupleId, false);
        if (conversation == null) return List.of();
        int limit = Math.max(1, Math.min(requestedLimit, 100));
        List<ChatMessage> latest = after == null
                ? messages.findByConversationIdOrderByCreatedAtDesc(conversation.getId(), PageRequest.of(0, limit))
                : messages.findByConversationIdAndCreatedAtGreaterThanEqualOrderByCreatedAtAsc(
                        conversation.getId(), after, PageRequest.of(0, limit));
        Map<UUID, UserAccount> members = members(coupleId);
        List<MessageView> result = new ArrayList<>(latest.size());
        if (after == null) {
            for (int i = latest.size() - 1; i >= 0; i--) {
                result.add(toView(latest.get(i), members));
            }
        } else {
            for (ChatMessage message : latest) {
                result.add(toView(message, members));
            }
        }
        return result;
    }

    @Transactional
    public MessageView sendText(UserAccount user, String text) {
        Couple couple = authorization.requireCouple(user);
        String normalized = text == null ? "" : text.trim();
        if (normalized.isEmpty() || normalized.length() > 2000) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Message must contain 1 to 2000 characters.");
        }
        Conversation conversation = conversationFor(couple.getId(), true);
        ChatMessage message = messages.save(new ChatMessage(conversation.getId(), couple.getId(),
                user.getId(), ChatMessage.Type.TEXT, normalized, null, null));
        return toView(message, members(couple.getId()));
    }

    @Transactional
    public MessageView sendVoice(UserAccount user, MultipartFile file, int durationSeconds) {
        Couple couple = authorization.requireCouple(user);
        if (durationSeconds < 1 || durationSeconds > 180) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Voice notes must be between 1 and 180 seconds.");
        }
        MediaAsset asset = media.store(file, user, MediaAsset.Kind.VOICE_NOTE);
        Conversation conversation = conversationFor(couple.getId(), true);
        ChatMessage message = messages.save(new ChatMessage(conversation.getId(), couple.getId(),
                user.getId(), ChatMessage.Type.VOICE, null, asset.getId(), durationSeconds));
        return toView(message, members(couple.getId()));
    }

    @Transactional(readOnly = true)
    public WallpaperView wallpaper(UserAccount user) {
        Couple couple = authorization.requireCouple(user);
        if (couple.getChatWallpaperAssetId() == null) return new WallpaperView(null, null);
        MediaAsset asset = media.require(couple.getChatWallpaperAssetId(), couple.getId(), MediaAsset.Kind.CHAT_WALLPAPER);
        return new WallpaperView(asset.getId(), media.url(asset));
    }

    @Transactional
    public WallpaperView updateWallpaper(UserAccount user, MultipartFile file) {
        UUID coupleId = authorization.requireCouple(user).getId();
        MediaAsset asset = media.store(file, user, MediaAsset.Kind.CHAT_WALLPAPER);
        Couple couple = couples.findLockedById(coupleId)
                .orElseThrow(() -> ApiException.notFound("Private space not found."));
        couple.setChatWallpaperAssetId(asset.getId());
        return new WallpaperView(asset.getId(), media.url(asset));
    }

    @Transactional
    public WallpaperView clearWallpaper(UserAccount user) {
        Couple couple = couples.findLockedById(authorization.requireCouple(user).getId())
                .orElseThrow(() -> ApiException.notFound("Private space not found."));
        couple.setChatWallpaperAssetId(null);
        return new WallpaperView(null, null);
    }

    private Conversation conversationFor(UUID coupleId, boolean create) {
        if (create) {
            couples.findLockedById(coupleId).orElseThrow(() -> ApiException.notFound("Private space not found."));
        }
        return conversations.findByCoupleId(coupleId).orElseGet(() -> {
            if (!create) return null;
            return conversations.save(new Conversation(coupleId));
        });
    }

    private Map<UUID, UserAccount> members(UUID coupleId) {
        Map<UUID, UserAccount> result = new HashMap<>();
        users.findAllByCoupleIdOrderByCreatedAtAsc(coupleId).forEach(member -> result.put(member.getId(), member));
        return result;
    }

    private MessageView toView(ChatMessage message, Map<UUID, UserAccount> members) {
        UserAccount sender = members.get(message.getSenderId());
        String avatarUrl = sender == null || sender.getProfileImageAssetId() == null
                ? null : media.url(sender.getProfileImageAssetId(), message.getCoupleId(), MediaAsset.Kind.PROFILE_PHOTO);
        String voiceUrl = message.getMediaAssetId() == null
                ? null : media.url(message.getMediaAssetId(), message.getCoupleId(), MediaAsset.Kind.VOICE_NOTE);
        return new MessageView(message.getId(), message.getSenderId(),
                sender == null ? "HideOUT member" : sender.getName(), avatarUrl,
                message.getType(), message.getBody(), voiceUrl,
                message.getVoiceDurationSeconds(), message.getCreatedAt());
    }

    public record MessageView(UUID id, UUID senderId, String senderName, String senderAvatarUrl,
            ChatMessage.Type type, String body, String voiceUrl, Integer voiceDurationSeconds, Instant createdAt) {}
    public record WallpaperView(UUID id, String url) {}
}
