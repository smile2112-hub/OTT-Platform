package com.cdac.flowflix.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Paths;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.core.exception.SdkException;

@Service
@ConditionalOnProperty(name = "storage.provider", havingValue = "s3")
public class S3StorageService implements StorageService, VideoStorage {

    private static final String POSTERS = "posters";
    private static final String BANNERS = "banners";
    private static final String VIDEOS = "videos";
    private static final String TRAILERS = "trailers";

    private final S3Client s3Client;
    private final String bucket;

    public S3StorageService(
            S3Client s3Client,
            @Value("${aws.s3.bucket}") String bucket) {
        if (bucket == null || bucket.isBlank()) {
            throw new IllegalStateException(
                    "AWS_S3_BUCKET must be set when STORAGE_PROVIDER=s3");
        }
        this.s3Client = s3Client;
        this.bucket = bucket;
    }

    @Override
    public String savePoster(MultipartFile file) throws IOException {
        return save(POSTERS, file);
    }

    @Override
    public String saveBanner(MultipartFile file) throws IOException {
        return save(BANNERS, file);
    }

    @Override
    public String saveVideo(MultipartFile file) throws IOException {
        return save(VIDEOS, file);
    }

    @Override
    public String saveTrailer(MultipartFile file) throws IOException {
        return save(TRAILERS, file);
    }

    @Override
    public byte[] getPoster(String filename) throws IOException {
        return read(POSTERS, filename);
    }

    @Override
    public byte[] getBanner(String filename) throws IOException {
        return read(BANNERS, filename);
    }

    @Override
    public byte[] getVideo(String filename) throws IOException {
        return read(VIDEOS, filename);
    }

    @Override
    public byte[] getTrailer(String filename) throws IOException {
        return read(TRAILERS, filename);
    }

    @Override
    public void deletePoster(String filename) throws IOException {
        delete(POSTERS, filename);
    }

    @Override
    public void deleteBanner(String filename) throws IOException {
        delete(BANNERS, filename);
    }

    @Override
    public void deleteVideo(String filename) throws IOException {
        delete(VIDEOS, filename);
    }

    @Override
    public void deleteTrailer(String filename) throws IOException {
        delete(TRAILERS, filename);
    }

    @Override
    public long getVideoSize(String filename) throws IOException {
        try {
            return s3Client.headObject(HeadObjectRequest.builder()
                    .bucket(bucket)
                    .key(key(VIDEOS, filename))
                    .build()).contentLength();
        } catch (SdkException exception) {
            throw new IOException("Unable to read video metadata from S3.", exception);
        }
    }

    @Override
    public InputStream getVideoStream(String filename, long start, long end) throws IOException {
        try {
            return s3Client.getObject(GetObjectRequest.builder()
                    .bucket(bucket)
                    .key(key(VIDEOS, filename))
                    .range("bytes=" + start + "-" + end)
                    .build());
        } catch (SdkException exception) {
            throw new IOException("Unable to stream video from S3.", exception);
        }
    }

    private String save(String folder, MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            return null;
        }

        String originalFilename = file.getOriginalFilename();
        String safeName = originalFilename == null ? "file"
                : Paths.get(originalFilename.replace('\\', '/')).getFileName().toString();
        if (safeName.isBlank()) {
            safeName = "file";
        }
        String filename = UUID.randomUUID() + "_" + safeName.replaceAll("\\s+", "_");

        try (InputStream input = file.getInputStream()) {
            String contentType = file.getContentType() == null
                    ? "application/octet-stream"
                    : file.getContentType();
            s3Client.putObject(PutObjectRequest.builder()
                            .bucket(bucket)
                            .key(key(folder, filename))
                            .contentType(contentType)
                            .build(),
                    RequestBody.fromInputStream(input, file.getSize()));
        } catch (SdkException exception) {
            throw new IOException("Unable to upload media to S3.", exception);
        }
        return filename;
    }

    private byte[] read(String folder, String filename) throws IOException {
        try (ResponseInputStream<GetObjectResponse> object = s3Client.getObject(
                GetObjectRequest.builder().bucket(bucket).key(key(folder, filename)).build())) {
            return object.readAllBytes();
        } catch (SdkException exception) {
            throw new IOException("Unable to read media from S3.", exception);
        }
    }

    private void delete(String folder, String filename) throws IOException {
        if (filename == null || filename.isBlank()) {
            return;
        }
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder()
                    .bucket(bucket)
                    .key(key(folder, filename))
                    .build());
        } catch (SdkException exception) {
            throw new IOException("Unable to delete media from S3.", exception);
        }
    }

    private String key(String folder, String filename) throws IOException {
        if (filename == null || filename.isBlank()
                || filename.contains("/") || filename.contains("\\")
                || filename.equals(".") || filename.equals("..")) {
            throw new IOException("Invalid media filename.");
        }
        return folder + "/" + filename;
    }
}
