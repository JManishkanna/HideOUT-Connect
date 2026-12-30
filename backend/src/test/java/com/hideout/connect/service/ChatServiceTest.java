package com.hideout.connect.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.hideout.connect.domain.ChatMessage;
import com.hideout.connect.domain.Conversation;
import com.hideout.connect.domain.Couple;
import com.hideout.connect.domain.UserAccount;
import com.hideout.connect.repository.ChatMessageRepository;
import com.hideout.connect.repository.ConversationRepository;
import com.hideout.connect.repository.CoupleRepository;
import com.hideout.connect.repository.UserAccountRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ChatServiceTest {
    @Test
    void textMessageUsesTheAuthenticatedMembersCoupleAndIdentity() {
        Couple couple = new Couple("Our HideOUT");
        UserAccount user = new UserAccount("Alex", "alex@example.com", "hashed", couple.getId());
        CoupleAuthorizationService authorization = mock(CoupleAuthorizationService.class);
        CoupleRepository couples = mock(CoupleRepository.class);
        ConversationRepository conversations = mock(ConversationRepository.class);
        ChatMessageRepository messages = mock(ChatMessageRepository.class);
        UserAccountRepository users = mock(UserAccountRepository.class);
        MediaService media = mock(MediaService.class);
        ChatService chat = new ChatService(authorization, couples, conversations, messages, users, media);

        when(authorization.requireCouple(user)).thenReturn(couple);
        when(couples.findLockedById(couple.getId())).thenReturn(Optional.of(couple));
        when(conversations.findByCoupleId(couple.getId())).thenReturn(Optional.empty());
        when(conversations.save(any(Conversation.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(messages.save(any(ChatMessage.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(users.findAllByCoupleIdOrderByCreatedAtAsc(couple.getId())).thenReturn(List.of(user));

        ChatService.MessageView result = chat.sendText(user, "  Thinking of you  ");

        assertEquals(user.getId(), result.senderId());
        assertEquals("Thinking of you", result.body());
        verify(messages).save(org.mockito.ArgumentMatchers.argThat(message ->
                message.getCoupleId().equals(couple.getId()) && message.getSenderId().equals(user.getId())));
    }
}
