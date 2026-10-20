package org.compedia.users.entities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RoleTest {

    @DisplayName("Should derive the role from the email domain, ignoring case and surrounding spaces")
    @Test
    void derivesRoleFromEmail() {
        assertEquals(Role.STUDENT, Role.fromEmail("jan.kowalski@student.pk.edu.pl"));
        assertEquals(Role.STUDENT, Role.fromEmail("  Jan@STUDENT.PK.EDU.PL "));
        assertEquals(Role.PROFESSOR, Role.fromEmail("anna.nowak@pk.edu.pl"));
        assertEquals(Role.USER, Role.fromEmail("someone@gmail.com"));
    }

    @DisplayName("Should not grant a role to lookalike domains or a missing email")
    @Test
    void rejectsLookalikeDomains() {
        assertEquals(Role.USER, Role.fromEmail("a@evilpk.edu.pl"));
        assertEquals(Role.USER, Role.fromEmail("a@pk.edu.pl.evil.com"));
        assertEquals(Role.USER, Role.fromEmail("a@mail.pk.edu.pl"));
        assertEquals(Role.USER, Role.fromEmail(null));
    }
}
