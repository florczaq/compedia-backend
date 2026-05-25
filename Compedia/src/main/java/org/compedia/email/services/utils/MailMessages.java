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
              <body style='margin:0; padding:0; background:#f5f5f5; font-family:Arial, sans-serif;'>
                <table width='100%%' cellpadding='0' cellspacing='0' style='padding:40px 0;'>
                  <tr>
                    <td align='center'>
                      <table width='480' cellpadding='0' cellspacing='0'
                             style='background:#ffffff; padding:30px; border-radius:8px;
                                    box-shadow:0 2px 8px rgba(0,0,0,0.08);'>
            
                        <tr>
                          <td style='font-size:20px; font-weight:bold; color:#333;'>
                            Hello %s
                          </td>
                        </tr>
            
                        <tr>
                          <td style='padding-top:15px; font-size:15px; color:#555; line-height:1.6;'>
                            We received a request to change your password.
                          </td>
                        </tr>
            
                        <tr>
                          <td style='padding-top:10px; font-size:15px; color:#555; line-height:1.6;'>
                            If you did not make this request, please ignore this email.
                          </td>
                        </tr>
            
                        <tr>
                          <td style='padding-top:20px; font-size:15px; color:#555; line-height:1.6;'>
                            To change your password, click the button below:
                          </td>
                        </tr>
            
                        <tr>
                          <td align='center' style='padding-top:25px;'>
                            <a href='%s'
                               style='background:#4CAF50; color:#fff; text-decoration:none;
                                      padding:12px 22px; border-radius:6px; font-size:16px;
                                      display:inline-block; font-weight:bold;'>
                              Change password
                            </a>
                          </td>
                        </tr>
            
                        <tr>
                          <td style='padding-top:30px; font-size:12px; color:#999; text-align:center;'>
                            If the button doesn''t work, copy and paste this link into your browser:<br>
                            <span style='color:#4CAF50;'>%s</span>
                          </td>
                        </tr>
            
                      </table>
                    </td>
                  </tr>
                </table>
              </body>
            </html>
            """.formatted(name, url, url);


    }
}
