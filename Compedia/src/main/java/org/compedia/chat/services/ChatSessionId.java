package org.compedia.chat.services;

import java.util.List;

/**
 * A chat session id is {@code <userId>_<userId>} with the two ids in sorted order, so every pair of users
 * has exactly one conversation no matter who opens it. User ids are UUIDs and never contain an underscore.
 */
public final class ChatSessionId {
    private static final String SEPARATOR = "_";

    private ChatSessionId () {
    }

    public static String of (String userA, String userB) {
        return userA.compareTo(userB) <= 0 ? userA + SEPARATOR + userB : userB + SEPARATOR + userA;
    }

    /**
     * The two participants of a session, or an empty list when the id is not a valid session id.
     */
    public static List<String> participants (String sessionId) {
        if (sessionId == null) return List.of();
        String[] parts = sessionId.split(SEPARATOR, -1);
        if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank() || parts[0].equals(parts[1])) {
            return List.of();
        }
        return List.of(parts[0], parts[1]);
    }

    public static boolean isParticipant (String sessionId, String userId) {
        return userId != null && participants(sessionId).contains(userId);
    }
}
