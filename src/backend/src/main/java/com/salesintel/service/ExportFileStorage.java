package com.salesintel.service;

import static com.salesintel.service.DataSupport.valueOrDefault;

import com.salesintel.model.Models.User;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@Service
public class ExportFileStorage {
  private final JdbcTemplate jdbc;
  private final String mode;
  private final Path root;
  private final S3Client s3Client;
  private final String s3Bucket;
  private final int retentionDays;

  public ExportFileStorage(
      JdbcTemplate jdbc,
      @Value("${sales-intel.file-storage.mode:database}") String mode,
      @Value("${sales-intel.file-storage.root:./runtime/exported-files}") String root,
      @Value("${sales-intel.file-storage.s3.endpoint:}") String s3Endpoint,
      @Value("${sales-intel.file-storage.s3.region:us-east-1}") String s3Region,
      @Value("${sales-intel.file-storage.s3.bucket:sales-intel-files}") String s3Bucket,
      @Value("${sales-intel.file-storage.s3.access-key:}") String s3AccessKey,
      @Value("${sales-intel.file-storage.s3.secret-key:}") String s3SecretKey,
      @Value("${sales-intel.file-storage.s3.path-style:true}") boolean s3PathStyle,
      @Value("${sales-intel.file-storage.retention-days:30}") int retentionDays) {
    this.jdbc = jdbc;
    this.mode = valueOrDefault(mode, "database").toLowerCase();
    this.root = Path.of(root).toAbsolutePath().normalize();
    this.s3Bucket = s3Bucket;
    this.retentionDays = Math.max(1, retentionDays);
    this.s3Client =
        "s3".equals(this.mode)
            ? createS3Client(s3Endpoint, s3Region, s3AccessKey, s3SecretKey, s3PathStyle)
            : null;
  }

  public void save(
      User user, String fileId, String fileName, String contentType, byte[] content) {
    StoredPayload payload = storePayload(fileId, fileName, content);
    jdbc.update(
        """
        INSERT INTO exported_files
          (id, tenant_id, owner_user_id, file_name, content_type, content, storage_backend, storage_path, expires_at)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
        """,
        fileId,
        user.tenantId(),
        user.id(),
        fileName,
        contentType,
        payload.databaseContent(),
        payload.storageBackend(),
        payload.storagePath(),
        LocalDateTime.now().plusDays(retentionDays));
  }

  public QuoteService.ExportedFile file(User user, String fileId) {
    StoredFile file =
        jdbc.query(
                """
                SELECT id, file_name, content_type, content, storage_backend, storage_path
                FROM exported_files
                WHERE id = ? AND tenant_id = ? AND owner_user_id = ?
                """,
                (rs, rowNum) ->
                    new StoredFile(
                        rs.getString("id"),
                        rs.getString("file_name"),
                        rs.getString("content_type"),
                        rs.getBytes("content"),
                        rs.getString("storage_backend"),
                        rs.getString("storage_path")),
                fileId,
                user.tenantId(),
                user.id())
            .stream()
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("File not found or expired"));
    byte[] content = readContent(file);
    jdbc.update(
        """
        UPDATE exported_files
        SET downloaded_count = downloaded_count + 1,
            last_downloaded_at = CURRENT_TIMESTAMP
        WHERE id = ? AND tenant_id = ? AND owner_user_id = ?
        """,
        file.id(),
        user.tenantId(),
        user.id());
    return new QuoteService.ExportedFile(file.id(), file.fileName(), file.contentType(), content);
  }

  private StoredPayload storePayload(String fileId, String fileName, byte[] content) {
    if (!"filesystem".equals(mode)) {
      if ("s3".equals(mode)) {
        return storeS3Payload(fileId, fileName, content);
      }
      return new StoredPayload("database", "", content);
    }
    try {
      Files.createDirectories(root);
      String safeName = fileId + "-" + fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
      Path target = root.resolve(safeName).normalize();
      if (!target.startsWith(root)) {
        throw new IllegalStateException("Invalid export file path");
      }
      Files.write(target, content);
      return new StoredPayload("filesystem", target.toString(), new byte[0]);
    } catch (Exception exception) {
      throw new IllegalStateException("Failed to store export file: " + exception.getMessage());
    }
  }

  private byte[] readContent(StoredFile file) {
    if (!"filesystem".equalsIgnoreCase(file.storageBackend())) {
      if ("s3".equalsIgnoreCase(file.storageBackend())) {
        return readS3Content(file.storagePath());
      }
      return file.content();
    }
    try {
      Path target = Path.of(file.storagePath()).toAbsolutePath().normalize();
      if (!target.startsWith(root) || !Files.exists(target)) {
        throw new IllegalArgumentException("File not found or expired");
      }
      return Files.readAllBytes(target);
    } catch (IllegalArgumentException exception) {
      throw exception;
    } catch (Exception exception) {
      throw new IllegalStateException("Failed to read export file: " + exception.getMessage());
    }
  }

  private StoredPayload storeS3Payload(String fileId, String fileName, byte[] content) {
    if (s3Client == null || s3Bucket == null || s3Bucket.isBlank()) {
      throw new IllegalStateException("S3 storage is not configured");
    }
    String objectKey = s3ObjectKey(fileId, fileName);
    s3Client.putObject(
        PutObjectRequest.builder()
            .bucket(s3Bucket)
            .key(objectKey)
            .contentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
            .build(),
        RequestBody.fromBytes(content));
    return new StoredPayload("s3", "s3://" + s3Bucket + "/" + objectKey, new byte[0]);
  }

  private byte[] readS3Content(String storagePath) {
    if (s3Client == null || storagePath == null || !storagePath.startsWith("s3://")) {
      throw new IllegalArgumentException("File not found or expired");
    }
    int slash = storagePath.indexOf('/', "s3://".length());
    if (slash < 0) {
      throw new IllegalArgumentException("File not found or expired");
    }
    String bucket = storagePath.substring("s3://".length(), slash);
    String key = storagePath.substring(slash + 1);
    try (var input =
        s3Client.getObject(GetObjectRequest.builder().bucket(bucket).key(key).build())) {
      return input.readAllBytes();
    } catch (Exception exception) {
      throw new IllegalArgumentException("File not found or expired");
    }
  }

  private S3Client createS3Client(
      String endpoint, String region, String accessKey, String secretKey, boolean pathStyle) {
    if (accessKey == null || accessKey.isBlank() || secretKey == null || secretKey.isBlank()) {
      throw new IllegalStateException("S3 access key and secret key are required when file-storage.mode=s3");
    }
    var builder =
        S3Client.builder()
            .region(Region.of(valueOrDefault(region, "us-east-1")))
            .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey)))
            .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(pathStyle).build());
    if (endpoint != null && !endpoint.isBlank()) {
      builder.endpointOverride(URI.create(endpoint));
    }
    return builder.build();
  }

  private String s3ObjectKey(String fileId, String fileName) {
    String safeName = fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
    return "exports/" + fileId + "/" + safeName;
  }

  private record StoredPayload(String storageBackend, String storagePath, byte[] databaseContent) {}

  private record StoredFile(
      String id,
      String fileName,
      String contentType,
      byte[] content,
      String storageBackend,
      String storagePath) {}
}
