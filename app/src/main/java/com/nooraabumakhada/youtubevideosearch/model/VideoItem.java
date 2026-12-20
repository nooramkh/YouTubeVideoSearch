package com.nooraabumakhada.youtubevideosearch.model;

public class VideoItem {
    private final String videoId;
    private final String title;
    private final String description;
    private final String publishTime;
    private final String channelTitle;
    private final String thumbnailUrl;

    public VideoItem(String videoId,
                     String title,
                     String description,
                     String publishTime,
                     String channelTitle,
                     String thumbnailUrl) {
        this.videoId = videoId;
        this.title = title;
        this.description = description;
        this.publishTime = publishTime;
        this.channelTitle = channelTitle;
        this.thumbnailUrl = thumbnailUrl;
    }

    public String getVideoId() {
        return videoId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getPublishTime() {
        return publishTime;
    }

    public String getChannelTitle() {
        return channelTitle;
    }

    public String getThumbnailUrl() {
        return thumbnailUrl;
    }
}