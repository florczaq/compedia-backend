package org.compedia.chat.resolvers;

import lombok.RequiredArgsConstructor;
import org.compedia.chat.dto.ChatSessionInfo;
import org.compedia.chat.dto.MessageDTO;
import org.compedia.chat.services.ChatService;
import org.compedia.common.exceptions.EntityNotFoundException;
import org.compedia.common.exceptions.ForbiddenOperationException;
import org.compedia.common.exceptions.IllegalArgumentCustomException;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class ChatSessionResolver {
    private final ChatService chatService;

    @QueryMapping
    @PreAuthorize("isAuthenticated()")
    public List<ChatSessionInfo> chatSessions (Authentication authentication) {
        return chatService.getChatSessionsForUser(authentication.getName());
    }

    @QueryMapping
    @PreAuthorize("isAuthenticated()")
    public List<MessageDTO> chatHistory (@Argument String sessionId, Authentication authentication)
      throws ForbiddenOperationException {
        return chatService.getChatHistoryForSession(sessionId, authentication.getName());
    }

    @QueryMapping
    @PreAuthorize("isAuthenticated()")
    public ChatSessionInfo chatSessionWith (@Argument String userId, Authentication authentication)
      throws EntityNotFoundException, IllegalArgumentCustomException {
        return chatService.getSessionWith(authentication.getName(), userId);
    }

}
