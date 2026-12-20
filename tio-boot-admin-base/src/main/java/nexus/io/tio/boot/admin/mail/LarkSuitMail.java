package nexus.io.tio.boot.admin.mail;

import nexus.io.tio.boot.extension.mail.SslMail;
import nexus.io.tio.utils.environment.EnvUtils;

public class LarkSuitMail {
  private final SslMail mail;

  public LarkSuitMail() {
    mail = new SslMail(EnvUtils.get("lark.mail.host"), EnvUtils.get("lark.mail.protocol"),
        EnvUtils.getInt("lark.mail.smpt.port"), EnvUtils.get("lark.mail.user"),
        EnvUtils.get("lark.mail.password"), EnvUtils.get("lark.mail.from"));
  }

  public void send(String to, String subject, String content, boolean isDebug) {
    try {
      mail.send(to, subject, content, isDebug);
    } catch (Exception e) {
      e.printStackTrace();
    }
  }

  public void sendHtml(String to, String subject, String html, boolean isDebug) {
    try {
      mail.sendHtml(to, subject, html, isDebug);
    } catch (Exception e) {
      e.printStackTrace();
    }
  }
}
