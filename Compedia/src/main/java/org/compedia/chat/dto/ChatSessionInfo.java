package org.compedia.chat.dto;

public record ChatSessionInfo(String corespondentName, String sessionId, MessageDTO lastMessage) {
}
