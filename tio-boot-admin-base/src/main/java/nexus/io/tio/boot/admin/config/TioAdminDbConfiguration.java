package nexus.io.tio.boot.admin.config;

import java.util.Arrays;

import nexus.io.db.activerecord.DbKit;
import nexus.io.openai.client.OpenAiClient;
import nexus.io.table.services.ApiTable;
import nexus.io.tio.boot.extension.db.DbConfig;

public class TioAdminDbConfiguration {
  public void config() {
    if (DbConfig.start(DbKit.MAIN_CONFIG_NAME, "jdbc.", 2) != null) {
      ApiTable.setEmbeddingFun(text -> Arrays.toString(OpenAiClient.embeddingArray(text)));
    }
  }
}
