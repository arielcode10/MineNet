package com.example.minenet;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PostModel {
    private String id; // Author's Firebase UID
    private String documentId; // Firestore Document ID
    private String author_name; // Author's email or display name
    private String caption;
    private String media_type;
    private String media_path;
    private List<String> media_paths;
    private String post_id;
    private Object timestamp;

    public PostModel() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getDocumentId() { return documentId; }
    public void setDocumentId(String documentId) { this.documentId = documentId; }

    public String getAuthor_name() { return author_name; }
    public void setAuthor_name(String author_name) { this.author_name = author_name; }

    public String getCaption() { return caption; }
    public void setCaption(String caption) { this.caption = caption; }

    public String getMedia_type() { return media_type; }
    public void setMedia_type(String media_type) { this.media_type = media_type; }

    public String getMedia_path() { return media_path; }
    public void setMedia_path(String media_path) { this.media_path = media_path; }

    public List<String> getMedia_paths() { return media_paths; }
    public void setMedia_paths(List<String> media_paths) { this.media_paths = media_paths; }

    public String getPost_id() { return post_id; }
    public void setPost_id(String post_id) { this.post_id = post_id; }

    public Object getTimestamp() { return timestamp; }
    public void setTimestamp(Object timestamp) { this.timestamp = timestamp; }

    public String getUserId() { return id; }
    public String getPostType() { return media_type; }
    public String getMediaPath() { return media_path; }

    public List<String> getMediaPaths() {
        if (media_paths != null && !media_paths.isEmpty()) {
            return media_paths;
        } else if (media_path != null && !media_path.isEmpty()) {
            return Collections.singletonList(media_path);
        } else {
            return new ArrayList<>();
        }
    }
}
