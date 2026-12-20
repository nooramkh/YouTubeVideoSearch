package com.nooraabumakhada.youtubevideosearch.network;

import android.net.Uri;
import android.util.Log;

import com.nooraabumakhada.youtubevideosearch.model.VideoItem;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class YouTubeNetworkUtils {

    private static final String LOG_TAG = YouTubeNetworkUtils.class.getSimpleName();

    private static final String BASE_SEARCH_URL = "https://www.googleapis.com/youtube/v3/search";
    private static final String API_KEY = "AIzaSyAEk7F_bbhTFUWxwJXDn5fzxviwCJYk7EY";

    private static final String PARAM_PART = "part";
    private static final String PARAM_TYPE = "type";
    private static final String PARAM_QUERY = "q";
    private static final String PARAM_MAX_RESULTS = "maxResults";
    private static final String PARAM_KEY = "key";
    private static final String PARAM_ORDER = "order";
    private static final String PARAM_VIDEO_DURATION = "videoDuration";

    private static final int DEFAULT_MAX_RESULTS = 15;

    public enum Status {
        SUCCESS,
        NO_RESULTS,
        INVALID_API_KEY,
        NETWORK_ERROR
    }

    public static class SearchResult {
        public final Status status;
        public final List<VideoItem> videos;

        public SearchResult(Status status, List<VideoItem> videos) {
            this.status = status;
            this.videos = videos;
        }
    }

    private YouTubeNetworkUtils() {
    }

    public static SearchResult searchVideos(String query, String orderBy, String videoDuration) {
        if (API_KEY == null || API_KEY.trim().isEmpty()) {
            return new SearchResult(Status.INVALID_API_KEY, new ArrayList<>());
        }

        HttpURLConnection connection = null;
        BufferedReader reader = null;

        try {
            Uri.Builder uriBuilder = Uri.parse(BASE_SEARCH_URL).buildUpon()
                    .appendQueryParameter(PARAM_PART, "snippet")
                    .appendQueryParameter(PARAM_TYPE, "video")
                    .appendQueryParameter(PARAM_QUERY, query)
                    .appendQueryParameter(PARAM_MAX_RESULTS, String.valueOf(DEFAULT_MAX_RESULTS))
                    .appendQueryParameter(PARAM_KEY, API_KEY);

            if (orderBy != null && !orderBy.isEmpty()) {
                uriBuilder.appendQueryParameter(PARAM_ORDER, orderBy);
            }

            if (videoDuration != null && !videoDuration.isEmpty() && !"any".equals(videoDuration)) {
                uriBuilder.appendQueryParameter(PARAM_VIDEO_DURATION, videoDuration);
            }

            URL requestUrl = new URL(uriBuilder.build().toString());
            connection = (HttpURLConnection) requestUrl.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(15000);
            connection.connect();

            int responseCode = connection.getResponseCode();
            InputStream stream = (responseCode >= 200 && responseCode < 300)
                    ? connection.getInputStream()
                    : connection.getErrorStream();

            if (stream == null) {
                return new SearchResult(Status.NETWORK_ERROR, new ArrayList<>());
            }

            reader = new BufferedReader(new InputStreamReader(stream));
            StringBuilder responseBuilder = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                responseBuilder.append(line).append("\n");
            }

            String rawJson = responseBuilder.toString();
            if (rawJson.trim().isEmpty()) {
                return new SearchResult(Status.NO_RESULTS, new ArrayList<>());
            }

            if (responseCode == 400 || responseCode == 403) {
                if (isApiKeyError(rawJson)) {
                    return new SearchResult(Status.INVALID_API_KEY, new ArrayList<>());
                }
                return new SearchResult(Status.NETWORK_ERROR, new ArrayList<>());
            }

            if (responseCode < 200 || responseCode >= 300) {
                return new SearchResult(Status.NETWORK_ERROR, new ArrayList<>());
            }

            List<VideoItem> parsedVideos = parseVideosJson(rawJson);
            if (parsedVideos.isEmpty()) {
                return new SearchResult(Status.NO_RESULTS, parsedVideos);
            }

            return new SearchResult(Status.SUCCESS, parsedVideos);

        } catch (IOException | JSONException e) {
            Log.e(LOG_TAG, "Error fetching or parsing YouTube results", e);
            return new SearchResult(Status.NETWORK_ERROR, new ArrayList<>());
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException e) {
                    Log.e(LOG_TAG, "Error closing reader", e);
                }
            }
        }
    }

    private static boolean isApiKeyError(String jsonResponse) {
        try {
            JSONObject root = new JSONObject(jsonResponse);
            JSONObject error = root.optJSONObject("error");
            if (error == null) {
                return false;
            }
            JSONArray errors = error.optJSONArray("errors");
            if (errors != null) {
                for (int i = 0; i < errors.length(); i++) {
                    JSONObject errItem = errors.optJSONObject(i);
                    if (errItem != null) {
                        String reason = errItem.optString("reason", "");
                        if ("keyInvalid".equals(reason) || "API_KEY_INVALID".equals(reason)) {
                            return true;
                        }
                    }
                }
            }
            String message = error.optString("message", "").toLowerCase();
            return message.contains("api key") || message.contains("key invalid");
        } catch (JSONException ignored) {
            return false;
        }
    }

    private static List<VideoItem> parseVideosJson(String jsonString) throws JSONException {
        List<VideoItem> videoList = new ArrayList<>();
        JSONObject root = new JSONObject(jsonString);
        JSONArray items = root.optJSONArray("items");

        if (items == null) {
            return videoList;
        }

        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.optJSONObject(i);
            if (item == null) {
                continue;
            }

            JSONObject idObj = item.optJSONObject("id");
            String videoId = (idObj != null) ? idObj.optString("videoId", "") : "";

            JSONObject snippet = item.optJSONObject("snippet");
            if (snippet == null) {
                continue;
            }

            String title = snippet.optString("title", "");
            String description = snippet.optString("description", "");
            String publishTime = formatPublishTime(snippet.optString("publishedAt", ""));
            String channelTitle = snippet.optString("channelTitle", "");
            String thumbnailUrl = extractBestThumbnailUrl(snippet.optJSONObject("thumbnails"));

            videoList.add(new VideoItem(
                    videoId,
                    title,
                    description,
                    publishTime,
                    channelTitle,
                    thumbnailUrl
            ));
        }

        return videoList;
    }

    private static String extractBestThumbnailUrl(JSONObject thumbnails) {
        if (thumbnails == null) {
            return "";
        }
        String[] preferredSizes = {"medium", "high", "default"};
        for (String size : preferredSizes) {
            JSONObject sizeObj = thumbnails.optJSONObject(size);
            if (sizeObj != null) {
                String url = sizeObj.optString("url", "");
                if (!url.isEmpty()) {
                    return url;
                }
            }
        }
        return "";
    }

    private static String formatPublishTime(String rawIsoDate) {
        if (rawIsoDate == null || rawIsoDate.isEmpty()) {
            return "";
        }
        int tIndex = rawIsoDate.indexOf('T');
        return (tIndex > 0) ? rawIsoDate.substring(0, tIndex) : rawIsoDate;
    }
}