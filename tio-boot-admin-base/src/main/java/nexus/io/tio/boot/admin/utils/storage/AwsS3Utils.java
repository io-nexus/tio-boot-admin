package nexus.io.tio.boot.admin.utils.storage;

import java.io.File;
import java.time.Duration;

import nexus.io.tio.boot.extension.storage.S3Storage;
import nexus.io.tio.utils.environment.EnvUtils;
import nexus.io.tio.utils.http.ContentTypeUtils;
import nexus.io.tio.utils.hutool.FilenameUtils;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.ProfileCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

/**
 * Tong Li
 */
public class AwsS3Utils {

  public static final String urlFormat = "https://%s.s3.%s.amazonaws.com/%s";

  public static final String bucketName = EnvUtils.get("AWS_S3_BUCKET_NAME");
  public static final String regionName = EnvUtils.get("AWS_S3_REGION_NAME");
  public static final String accessKeyId = EnvUtils.get("AWS_S3_ACCESS_KEY_ID");
  public static final String secretAccessKey = EnvUtils.get("AWS_S3_SECRET_ACCESS_KEY");
  public static final String domain = EnvUtils.getStr("AWS_S3_BUCKET_DOMAIN");
  public static final String AWS_PROFILE = EnvUtils.getStr("AWS_PROFILE");

  public static final Duration DEFAULT_PRESIGN_EXPIRES = Duration.ofMinutes(30);

  private static final S3Storage STORAGE = S3Storage.aws(regionName, resolveCredentialsProvider(), bucketName, domain);

  // -------------------------
  // Upload
  // -------------------------

  public static PutObjectResponse upload(String targetName, byte[] fileContent, String suffix) {
    return upload(bucketName, targetName, fileContent, suffix);
  }

  public static PutObjectResponse upload(String bucketName, String targetName, byte[] fileContent, String suffix) {
    try {
      String contentType = ContentTypeUtils.getContentType(suffix);
      return STORAGE.upload(bucketName, targetName, fileContent, contentType);
    } catch (Exception e) {
      throw new RuntimeException("S3 upload failed, bucket=" + bucketName + ", key=" + targetName, e);
    }
  }

  public static PutObjectResponse upload(String targetName, File file) {
    return upload(bucketName, targetName, file);
  }

  public static PutObjectResponse upload(String bucketName, String targetName, File file) {
    String name = file.getName();
    String suffix = FilenameUtils.getSuffix(name);
    String contentType = ContentTypeUtils.getContentType(suffix);

    try {
      return STORAGE.upload(bucketName, targetName, file, contentType);
    } catch (Exception e) {
      throw new RuntimeException("S3 upload failed, bucket=" + bucketName + ", key=" + targetName, e);
    }
  }

  // -------------------------
  // Public URL
  // -------------------------

  public static String getUrl(String targetUri) {
    return getUrl(regionName, bucketName, targetUri);
  }

  public static String getUrl(String bucketName, String targetUri) {
    return getUrl(regionName, bucketName, targetUri);
  }

  // Admin keeps the supplied URI verbatim and uses its CDN for all AWS buckets.
  public static String getUrl(String regionName, String bucketName, String targetUri) {
    if (isNotBlank(domain)) {
      return "https://" + domain + "/" + targetUri;
    } else {
      return String.format(urlFormat, bucketName, regionName, targetUri);
    }
  }

  // -------------------------
  // Presigned Download URL
  // -------------------------

  public static String getPresignedDownloadUrl(String targetUri) {
    return getPresignedDownloadUrl(regionName, bucketName, targetUri, DEFAULT_PRESIGN_EXPIRES, null, null);
  }

  public static String getPresignedDownloadUrl(String bucket, String targetUri) {
    return getPresignedDownloadUrl(regionName, bucket, targetUri, DEFAULT_PRESIGN_EXPIRES, null, null);
  }

  public static String getPresignedDownloadUrl(String regionName, String bucket, String targetUri) {
    return getPresignedDownloadUrl(regionName, bucket, targetUri, DEFAULT_PRESIGN_EXPIRES, null, null);
  }

  public static String getPresignedDownloadUrl(String regionName, String bucket, String targetUri,
      String downloadFilename, String contentType) {
    return getPresignedDownloadUrl(regionName, bucket, targetUri, DEFAULT_PRESIGN_EXPIRES, downloadFilename,
        contentType);
  }

  public static String getPresignedDownloadUrl(String regionName, String bucket, String targetUri,
      String downloadFilename) {
    String suffix = FilenameUtils.getSuffix(downloadFilename);
    String contentType = ContentTypeUtils.getContentType(suffix);
    return getPresignedDownloadUrl(regionName, bucket, targetUri, DEFAULT_PRESIGN_EXPIRES, downloadFilename,
        contentType);
  }

  /**
   * @param regionName       AWS region
   * @param bucket           bucket name
   * @param key              object key
   * @param expires          过期时间（S3 限制最大 7 天）
   * @param downloadFilename 下载文件名，可选
   * @param contentType      响应 Content-Type，可选
   */
  public static String getPresignedDownloadUrl(String regionName, String bucket, String key, Duration expires,
      String downloadFilename, String contentType) {
    try {
      return STORAGE.presignGet(regionName, bucket, key, expires, downloadFilename, contentType);
    } catch (Exception e) {
      throw new RuntimeException(
          "Generate presigned download url failed, region=" + regionName + ", bucket=" + bucket + ", key=" + key, e);
    }
  }

  // -------------------------
  // Client / Presigner builders
  // -------------------------

  public static S3Client buildClient() {
    return STORAGE.client();
  }

  public static S3Presigner buildPresigner() {
    return STORAGE.presigner();
  }

  public static S3Presigner buildPresigner(String regionName) {
    return !isNotBlank(regionName) || regionName.equals(AwsS3Utils.regionName) ? buildPresigner()
        : STORAGE.createPresigner(regionName);
  }

  private static AwsCredentialsProvider resolveCredentialsProvider() {
    if (isNotBlank(accessKeyId) && isNotBlank(secretAccessKey)) {
      AwsBasicCredentials awsCreds = AwsBasicCredentials.create(accessKeyId, secretAccessKey);
      return StaticCredentialsProvider.create(awsCreds);
    } else if (isNotBlank(AWS_PROFILE)) {
      return ProfileCredentialsProvider.create(AWS_PROFILE);
    } else {
      return DefaultCredentialsProvider.create();
    }
  }

  private static boolean isNotBlank(String str) {
    return str != null && !str.trim().isEmpty();
  }

  public static String getBucketName() {
    return bucketName;
  }

  public static String getRegionName() {
    return regionName;
  }

  public static void shutdown() {
    STORAGE.close();
  }
}