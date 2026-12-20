package nexus.io.tio.boot.admin.utils.storage;

import java.io.File;
import java.time.Duration;

import nexus.io.tio.boot.extension.storage.S3Storage;
import nexus.io.tio.utils.environment.EnvUtils;
import nexus.io.tio.utils.http.ContentTypeUtils;
import nexus.io.tio.utils.hutool.FilenameUtils;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

/** S3-compatible MinIO storage with shared clients and path-style addressing. */
public class MinioUtils {

  public static final String domain = EnvUtils.getStr("MINIO_BUCKET_DOMAIN");
  public static final String bucketName = EnvUtils.getStr("MINIO_BUCKET_NAME");
  public static final String accessKeyId = EnvUtils.getStr("MINIO_ACCESS_KEY_ID");
  public static final String secretAccessKey = EnvUtils.getStr("MINIO_SECRET_ACCESS_KEY");
  public static final String endpoint = EnvUtils.getStr("MINIO_ENDPOINT");
  public static final String regionName = EnvUtils.getStr("MINIO_REGION", "us-east-1");

  public static final Duration DEFAULT_PRESIGN_EXPIRES = Duration.ofMinutes(30);

  private static final String DEFAULT_REGION = resolveRegion(regionName);
  private static final S3Storage STORAGE = new S3Storage(endpoint, DEFAULT_REGION, accessKeyId, secretAccessKey,
      bucketName, domain);

  public static PutObjectResponse upload(String targetName, byte[] fileContent, String suffix) {
    return upload(bucketName, targetName, fileContent, suffix);
  }

  public static PutObjectResponse upload(String bucketName, String targetName, byte[] fileContent, String suffix) {
    try {
      return STORAGE.upload(bucketName, targetName, fileContent, ContentTypeUtils.getContentType(suffix));
    } catch (Exception e) {
      throw new RuntimeException("MinIO upload failed, bucket=" + bucketName + ", key=" + targetName, e);
    }
  }

  public static PutObjectResponse upload(String targetName, File file) {
    return upload(bucketName, targetName, file);
  }

  public static PutObjectResponse upload(String bucketName, String targetName, File file) {
    String contentType = ContentTypeUtils.getContentType(FilenameUtils.getSuffix(file.getName()));
    try {
      return STORAGE.upload(bucketName, targetName, file, contentType);
    } catch (Exception e) {
      throw new RuntimeException("MinIO upload failed, bucket=" + bucketName + ", key=" + targetName, e);
    }
  }

  public static String getUrl(String targetUri) {
    return getUrl(bucketName, targetUri);
  }

  public static String getUrl(String bucketName, String targetUri) {
    return STORAGE.publicUrl(bucketName, targetUri);
  }

  public static String getUrl(String regionName, String bucketName, String targetUri) {
    return getUrl(bucketName, targetUri);
  }

  public static String getPresignedDownloadUrl(String targetUri) {
    return getPresignedDownloadUrl(DEFAULT_REGION, bucketName, targetUri, DEFAULT_PRESIGN_EXPIRES, null, null);
  }

  public static String getPresignedDownloadUrl(String bucket, String targetUri) {
    return getPresignedDownloadUrl(DEFAULT_REGION, bucket, targetUri, DEFAULT_PRESIGN_EXPIRES, null, null);
  }

  public static String getPresignedDownloadUrl(String regionName, String bucket, String targetUri) {
    return getPresignedDownloadUrl(regionName, bucket, targetUri, DEFAULT_PRESIGN_EXPIRES, null, null);
  }

  public static String getPresignedDownloadUrl(String regionName, String bucket, String targetUri,
      String downloadFilename) {
    String suffix = FilenameUtils.getSuffix(downloadFilename);
    String contentType = ContentTypeUtils.getContentType(suffix);
    return getPresignedDownloadUrl(regionName, bucket, targetUri, DEFAULT_PRESIGN_EXPIRES, downloadFilename,
        contentType);
  }

  public static String getPresignedDownloadUrl(String bucket, String key, Duration expires, String downloadFilename,
      String contentType) {
    return getPresignedDownloadUrl(DEFAULT_REGION, bucket, key, expires, downloadFilename, contentType);
  }

  public static String getPresignedDownloadUrl(String regionName, String bucket, String key, Duration expires,
      String downloadFilename, String contentType) {
    String resolvedRegion = resolveRegion(regionName);
    try {
      return STORAGE.presignGet(resolvedRegion, bucket, key, expires, downloadFilename, contentType);
    } catch (Exception e) {
      throw new RuntimeException(
          "Generate MinIO presigned download url failed, region=" + resolvedRegion + ", bucket=" + bucket
              + ", key=" + key, e);
    }
  }

  public static S3Client buildClient() {
    return STORAGE.client();
  }

  public static S3Client buildClient(String regionName) {
    String resolvedRegion = resolveRegion(regionName);
    return DEFAULT_REGION.equals(resolvedRegion) ? buildClient() : STORAGE.createClient(resolvedRegion);
  }

  public static S3Presigner buildPresigner() {
    return STORAGE.presigner();
  }

  public static S3Presigner buildPresigner(String regionName) {
    String resolvedRegion = resolveRegion(regionName);
    return DEFAULT_REGION.equals(resolvedRegion) ? buildPresigner() : STORAGE.createPresigner(resolvedRegion);
  }

  private static String resolveRegion(String regionName) {
    return regionName == null || regionName.trim().isEmpty() ? "us-east-1" : regionName;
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
