package org.compedia.email.services.utils;

public final class MailMessages {

    private MailMessages() {

    }

    public static String changeEmail(String name, String url) {
        return """
            <html>
                <body>
                    <p>Hello %s</p>
                    <p>We recieved a request to change your email address for Compedia account.</p>
                    <p>If you did not make this request, please ignore this email.</p>
                    <p>To confirm and activate new email click on the link below.</p>
                    <a href="%s">Confirm new email</a>
                </body>
            </html>
            """.formatted(name, url);
    }

    public static String changePassword(String name, String url) {
        return """
            <html>
                <body>
                    <p>Hello %s</p>
                    <p>We recieved a request to change your password.</p>
                    <p>If you did not make this request, please ignore this email.</p>
                    <p>To change your password, please click the link below:</p>
                    <a href="%s">Change password</a>
                </body>
            </html>
            """.formatted(name, url);
    }
}
