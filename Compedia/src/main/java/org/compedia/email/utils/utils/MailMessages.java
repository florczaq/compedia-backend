package org.compedia.email.utils.utils;

@SuppressWarnings("unused")
public final class MailMessages {

    private MailMessages() {}

    private static String baseTemplate(String title, String message, String buttonText, String url) {
        String template = """
        <html>
          <body style="margin:0; padding:0; background:#f5f5f5; font-family:Arial, sans-serif;">
            <table width="100%" cellpadding="0" cellspacing="0" style="padding:40px 0;">
              <tr>
                <td align="center">
                  <table width="480" cellpadding="0" cellspacing="0"
                         style="background:#ffffff; padding:30px; border-radius:12px;
                                box-shadow:0 4px 16px rgba(0,0,0,0.12);">
                    <tr>
                      <td style="font-size:24px; font-weight:bold; color:#222; text-align:center;">
                        {{title}}
                      </td>
                    </tr>

                    <tr>
                      <td style="padding-top:20px; font-size:15px; color:#555; line-height:1.7;">
                        {{message}}
                      </td>
                    </tr>

                    <tr>
                      <td align="center" style="padding-top:30px;">
                        <a href="{{url}}"
                           style="background:#4CAF50; color:#fff; text-decoration:none;
                                  padding:14px 28px; border-radius:8px; font-size:16px;
                                  display:inline-block; font-weight:bold;">
                          {{button}}
                        </a>
                      </td>
                    </tr>

                  </table>
                </td>
              </tr>
            </table>
          </body>
        </html>
        """;

        return template
            .replace("{{title}}", title)
            .replace("{{message}}", message)
            .replace("{{url}}", url)
            .replace("{{button}}", buttonText);
    }



    public static String changeEmail(String name, String url) {
        String title = "Hello " + name;
        String message = """
            We received a request to change your email address for your Compedia account.<br><br>
            If you did not make this request, please ignore this email.<br><br>
            To confirm and activate your new email, click the button below:
            """;
        return baseTemplate(title, message, "Confirm new email", url);
    }

    public static String confirmEmail(String name, String url) {
        String title = "Hello " + name;
        String message = """
            Thanks for creating a Compedia account.<br><br>
            Please confirm your email address by clicking the button below. The link is valid for 24 hours.<br><br>
            If you did not create this account, please ignore this email.
            """;
        return baseTemplate(title, message, "Confirm email", url);
    }

    public static String changePassword(String name, String url) {
        String title = "Hello " + name;
        String message = """
            We received a request to change your password.<br><br>
            If you did not make this request, please ignore this email.<br><br>
            To change your password, click the button below:
            """;
        return baseTemplate(title, message, "Change password", url);
    }
}
