package nexus.io.tio.boot.admin.utils.storage;

import java.net.URI;
import java.time.Duration;

import nexus.io.tio.utils.environment.EnvUtils;

/** Run in a fresh JVM: the Admin adapters read their configuration once. No HTTP requests. */
public class S3StorageOfflineCheck {
  public static void main(String[] args) {
    EnvUtils.set("MINIO_ENDPOINT", "http://localhost:9000/");
    EnvUtils.set("MINIO_BUCKET_DOMAIN", "files.example.invalid/assets/");
    EnvUtils.set("MINIO_REGION", "us-east-1");
    EnvUtils.set("MINIO_BUCKET_NAME", "primary");
    EnvUtils.set("MINIO_ACCESS_KEY_ID", "offline");
    EnvUtils.set("MINIO_SECRET_ACCESS_KEY", "offline");
    EnvUtils.set("AWS_S3_BUCKET_DOMAIN", "");
    EnvUtils.set("AWS_S3_BUCKET_NAME", "primary");
    EnvUtils.set("AWS_S3_REGION_NAME", "us-east-1");
    EnvUtils.set("AWS_S3_ACCESS_KEY_ID", "offline");
    EnvUtils.set("AWS_S3_SECRET_ACCESS_KEY", "offline");

    try {
      String key = "dir/中文 +#?.txt";
      String encoded = "dir/%E4%B8%AD%E6%96%87%20%2B%23%3F.txt";
      require(MinioUtils.getUrl(key).equals("https://files.example.invalid/assets/" + encoded), "MinIO CDN");
      require(MinioUtils.getUrl("other", key).equals("http://localhost:9000/other/" + encoded), "MinIO bucket");
      require(MinioUtils.buildPresigner() == MinioUtils.buildPresigner("us-east-1"), "MinIO presigner reuse");
      URI minio = URI.create(MinioUtils.getPresignedDownloadUrl("eu-west-1", "other", key, "report 1.txt"));
      require(minio.getAuthority().equals("localhost:9000") && minio.getPath().equals("/other/" + key), "MinIO path");
      require(minio.getQuery().contains("/eu-west-1/s3/aws4_request"), "MinIO signing region");
      require(minio.getQuery().contains("response-content-type=text/plain"), "Derived content type");
      require(minio.getQuery().contains("filename*=UTF-8''report%201.txt"), "Download filename");
      require(minio.getQuery().contains("X-Amz-Expires=1800"), "Default expiration");

      require(AwsS3Utils.getUrl("eu-west-1", "other", encoded)
          .equals("https://other.s3.eu-west-1.amazonaws.com/" + encoded), "AWS URI must not be re-encoded");
      require(AwsS3Utils.buildPresigner() == AwsS3Utils.buildPresigner("us-east-1"), "AWS presigner reuse");
      URI aws = URI.create(AwsS3Utils.getPresignedDownloadUrl("eu-west-1", "other", key, Duration.ofMinutes(2),
          null, "application/pdf"));
      require(aws.getHost().equals("other.s3.eu-west-1.amazonaws.com") && aws.getPath().equals("/" + key), "AWS URL");
      require(aws.getQuery().contains("/eu-west-1/s3/aws4_request"), "AWS signing region");
      require(aws.getQuery().contains("response-content-disposition=attachment"), "Default disposition");
      require(aws.getQuery().contains("response-content-type=application/pdf"), "Explicit content type");
      require(aws.getQuery().contains("X-Amz-Expires=120"), "Custom expiration");
      System.out.println("PASS: MinIO and AWS public URLs and offline download signatures");
    } finally {
      MinioUtils.shutdown();
      AwsS3Utils.shutdown();
    }
  }

  private static void require(boolean condition, String message) {
    if (!condition) {
      throw new AssertionError(message);
    }
  }
}
