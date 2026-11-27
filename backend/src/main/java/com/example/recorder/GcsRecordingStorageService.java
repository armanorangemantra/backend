package com.example.recorder;

import com.google.cloud.storage.Blob;
import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.Storage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/** Active when app.storage=gcs. Chunks are stored as objects and merged with GCS compose. */
@Service
@ConditionalOnProperty(name = "app.storage", havingValue = "gcs")
public class GcsRecordingStorageService implements RecordingStorageService {

    private static final int COMPOSE_LIMIT = 32;
    private static final String CONTENT_TYPE = "video/webm";

    private final Storage storage;
    private final String bucket;

    public GcsRecordingStorageService(Storage storage, @Value("${app.gcs-bucket}") String bucket) {
        this.storage = storage;
        this.bucket = bucket;
    }

    @Override
    public void saveChunk(String id, int index, byte[] data) {
        BlobInfo info = BlobInfo.newBuilder(BlobId.of(bucket, tmpPrefix(id) + String.format("%06d", index)))
                .setContentType(CONTENT_TYPE).build();
        storage.create(info, data);
    }

    @Override
    public String complete(String id) {
        String finalName = "recordings/" + id + ".webm";
        List<String> current = new ArrayList<>();
        for (Blob b : storage.list(bucket, Storage.BlobListOption.prefix(tmpPrefix(id))).iterateAll()) {
            current.add(b.getName());
        }
        if (current.isEmpty()) {
            throw new IllegalStateException("No chunks uploaded for " + id);
        }

        int round = 0;
        while (current.size() > COMPOSE_LIMIT) {
            List<String> next = new ArrayList<>();
            for (int i = 0, g = 0; i < current.size(); i += COMPOSE_LIMIT, g++) {
                List<String> group = current.subList(i, Math.min(i + COMPOSE_LIMIT, current.size()));
                String target = tmpPrefix(id) + "merge-" + round + "-" + String.format("%04d", g);
                compose(group, target);
                next.add(target);
            }
            current = next;
            round++;
        }
        compose(current, finalName);

        for (Blob b : storage.list(bucket, Storage.BlobListOption.prefix(tmpPrefix(id))).iterateAll()) {
            b.delete();
        }
        return "gs://" + bucket + "/" + finalName;
    }

    private void compose(List<String> sources, String target) {
        Storage.ComposeRequest req = Storage.ComposeRequest.newBuilder()
                .addSource(sources)
                .setTarget(BlobInfo.newBuilder(BlobId.of(bucket, target)).setContentType(CONTENT_TYPE).build())
                .build();
        storage.compose(req);
    }

    private String tmpPrefix(String id) {
        return "tmp/" + id + "/";
    }
}
