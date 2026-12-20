package nexus.io.tio.boot.admin.services;

import java.io.IOException;

import nexus.io.db.activerecord.Db;
import nexus.io.db.activerecord.Row;
import nexus.io.jfinal.aop.Aop;
import nexus.io.model.body.RespBodyVo;
import nexus.io.tio.boot.admin.consts.TioBootAdminTableNames;
import nexus.io.tio.boot.admin.vo.AppUserLoginVo;
import nexus.io.tio.boot.extension.oauth.OAuthClient;
import nexus.io.tio.boot.extension.oauth.OAuthClient.Provider;
import nexus.io.tio.utils.environment.EnvUtils;
import nexus.io.tio.utils.snowflake.SnowflakeIdUtils;

public class AppUserGoogleService {

  private final OAuthClient oauth = new OAuthClient();

  /**
   * 使用 Google 授权码进行登录
   */
  public RespBodyVo login(String code, String redirectUri) {
    String clientId = EnvUtils.get("GOOGLE_CLIENT_ID");
    String clientSecret = EnvUtils.get("GOOGLE_CLIENT_SECRET");
    OAuthClient.Identity identity;
    try {
      identity = oauth.exchange(Provider.GOOGLE, clientId, clientSecret, redirectUri, code);
    } catch (IOException | IllegalArgumentException e) {
      return RespBodyVo.fail("Google 授权失败");
    }

    Row row = Db.findFirst("SELECT id FROM app_users WHERE google_id = ?", identity.id);
    String userId;
    String name = identity.name;
    String photo_url = identity.avatarUrl;
    String email = identity.email;

    if (row == null) {
      Row emailRow = Db.findFirst("SELECT id,email FROM app_users WHERE email = ?", email);
      if (emailRow == null) {
        long longId = SnowflakeIdUtils.id();
        userId = String.valueOf(longId);
        Row user = Row.by("id", userId).set("email", email).set("display_name", name).set("photo_url", photo_url);
        Db.save(TioBootAdminTableNames.app_users, user);
      } else {
        userId = emailRow.getString("id");
      }
    } else {
      userId = row.getString("id");
    }

    Long timeout = EnvUtils.getLong("app.token.timeout", 604800L);
    Long tokenTimeout = System.currentTimeMillis() / 1000 + timeout;
    AppUserService appUserService = Aop.get(AppUserService.class);
    String token = appUserService.createToken(userId, tokenTimeout);
    String refreshToken = appUserService.createRefreshToken(userId);

    AppUserLoginVo appUserLoginVo = new AppUserLoginVo(userId, name, email, photo_url, refreshToken, token, tokenTimeout.intValue());
    return RespBodyVo.ok(appUserLoginVo);
  }
}