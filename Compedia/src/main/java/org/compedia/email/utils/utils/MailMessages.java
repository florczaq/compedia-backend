package org.compedia.email.utils.utils;

@SuppressWarnings("unused")
public final class MailMessages {

    private MailMessages() {}

    private static String baseTemplate(String title, String message, String buttonText, String url) {
        return """
            <html>
              <body style='margin:0; padding:0; background:#f5f5f5; font-family:Arial, sans-serif;'>
                <table width='100%%' cellpadding='0' cellspacing='0' style='padding:40px 0;'>
                  <tr>
                    <td align='center'>
                      <table width='480' cellpadding='0' cellspacing='0'
                             style='background:#ffffff; padding:30px; border-radius:8px;
                                    box-shadow:0 2px 8px rgba(0,0,0,0.08);'>
                        <tr>
                          <td style='font-size:20px; font-weight:bold; color:#333;'>
                            %s
                          </td>
                        </tr>

                        <tr>
                          <td style='padding-top:15px; font-size:15px; color:#555; line-height:1.6;'>
                            %s
                          </td>
                        </tr>

                        <tr>
                          <td align='center' style='padding-top:25px;'>
                            <a href='%s'
                               style='background:#4CAF50; color:#fff; text-decoration:none;
                                      padding:12px 22px; border-radius:6px; font-size:16px;
                                      display:inline-block; font-weight:bold;'>
                              %s
                            </a>
                          </td>
                        </tr>

                        <tr>
                          <td style='padding-top:30px; font-size:12px; color:#999; text-align:center;'>
                            If the button doesn't work, copy and paste this link:<br>
                            <span style='color:#4CAF50;'>%s</span>
                          </td>
                        </tr>

                      </table>
                    </td>
                  </tr>
                </table>
              </body>
            </html>
            """.formatted(title, message, url, buttonText, url);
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
