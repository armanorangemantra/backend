package com.example.recorder;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/recordings")
public class RecordingController {

    private final RecordingStorageService service;

    public RecordingController(RecordingStorageService service) {
        this.service = service;
    }

    /** Starts a new recording session. */
    @PostMapping
    public Map<String, String> start() {
        return Map.of("id", UUID.randomUUID().toString());
    }

    /** Receives one MediaRecorder chunk (raw bytes). */
    @PutMapping(value = "/{id}/chunks/{index}", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public Map<String, Object> chunk(@PathVariable String id, @PathVariable int index, @RequestBody byte[] body) {
        validate(id);
        if (index < 0 || index > 999_999) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bad chunk index");
        }
        service.saveChunk(id, index, body);
        return Map.of("index", index, "bytes", body.length);
    }

    /** Merges all chunks into the final video object. */
    @PostMapping("/{id}/complete")
    public Map<String, String> complete(@PathVariable String id) {
        validate(id);
        try {
            return Map.of("object", service.complete(id));
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage());
        }
    }

    private void validate(String id) {
        try {
            UUID.fromString(id); // prevents path tricks in object names
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid id");
        }
    }
}
