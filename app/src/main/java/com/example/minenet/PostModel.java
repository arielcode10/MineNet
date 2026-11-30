package com.example.minenet;

import com.google.firebase.firestore.PropertyName;

public class PostModel {
    private String id;
    private String caption;
    @PropertyName("media_type")
    private String postType;
    @PropertyName("media_path")
    private String mediaPath;
    private long timestamp;

    public PostModel() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    @PropertyName("id")
    public String getUserId() { return id; }
    @PropertyName("id")
    public void setUserId(String userId) { this.id = userId; }

    public String getCaption() { return caption; }
    public void setCaption(String caption) { this.caption = caption; }

    @PropertyName("media_type")
    public String getPostType() { return postType; }
    @PropertyName("media_type")
    public void setPostType(String postType) { this.postType = postType; }

    @PropertyName("media_path")
    public String getMediaPath() { return mediaPath; }
    @PropertyName("media_path")
    public void setMediaPath(String mediaPath) { this.mediaPath = mediaPath; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}
