package com.nooraabumakhada.youtubevideosearch.adapter;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.nooraabumakhada.youtubevideosearch.R;
import com.nooraabumakhada.youtubevideosearch.model.VideoItem;

import java.util.ArrayList;
import java.util.List;

public class VideoAdapter extends RecyclerView.Adapter<VideoAdapter.VideoViewHolder> {

    private final List<VideoItem> videoItems = new ArrayList<>();

    public void setVideos(List<VideoItem> newVideos) {
        videoItems.clear();
        if (newVideos != null) {
            videoItems.addAll(newVideos);
        }
        notifyDataSetChanged();
    }

    public void clearVideos() {
        videoItems.clear();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VideoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_video_result, parent, false);
        return new VideoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VideoViewHolder holder, int position) {
        VideoItem item = videoItems.get(position);
        Context context = holder.itemView.getContext();

        holder.tvVideoTitle.setText(item.getTitle());
        holder.tvChannelTitle.setText(item.getChannelTitle());
        holder.tvPublishTime.setText(item.getPublishTime());
        holder.tvDescription.setText(item.getDescription());

        Glide.with(context)
                .load(item.getThumbnailUrl())
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.stat_notify_error)
                .centerCrop()
                .into(holder.ivThumbnail);

        holder.itemView.setOnClickListener(v -> {
            if (item.getVideoId() != null && !item.getVideoId().isEmpty()) {
                Uri videoUri = Uri.parse("https://www.youtube.com/watch?v=" + item.getVideoId());
                Intent intent = new Intent(Intent.ACTION_VIEW, videoUri);
                context.startActivity(intent);
            }
        });
    }

    @Override
    public int getItemCount() {
        return videoItems.size();
    }

    static class VideoViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivThumbnail;
        final TextView tvVideoTitle;
        final TextView tvChannelTitle;
        final TextView tvPublishTime;
        final TextView tvDescription;

        VideoViewHolder(@NonNull View itemView) {
            super(itemView);
            ivThumbnail = itemView.findViewById(R.id.ivThumbnail);
            tvVideoTitle = itemView.findViewById(R.id.tvVideoTitle);
            tvChannelTitle = itemView.findViewById(R.id.tvChannelTitle);
            tvPublishTime = itemView.findViewById(R.id.tvPublishTime);
            tvDescription = itemView.findViewById(R.id.tvDescription);
        }
    }
}