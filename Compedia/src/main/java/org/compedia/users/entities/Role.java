package org.compedia.users.entities;

import java.util.Locale;

public enum Role {
    STUDENT, PROFESSOR, ADMIN, USER;

    private static final String STUDENT_DOMAIN = "@student.pk.edu.pl";
    private static final String PROFESSOR_DOMAIN = "@pk.edu.pl";

    /**
     * Role granted on registration, derived from the email domain. ADMIN is never derived from the email.
     */
    public static Role fromEmail (String email) {
        String normalized = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        if (normalized.endsWith(STUDENT_DOMAIN)) {
            return STUDENT;
        }
        if (normalized.endsWith(PROFESSOR_DOMAIN)) {
            return PROFESSOR;
        }
        return USER;
    }
}
