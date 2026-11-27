package com.example.recorder;

public interface RecordingStorageService {
    void saveChunk(String id, int index, byte[] data);

    /** Merges all chunks into one video and returns where it was saved. */
    String complete(String id);
}
