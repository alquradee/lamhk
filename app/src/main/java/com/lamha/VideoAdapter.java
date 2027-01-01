package com.lamha.app;

import android.app.Activity;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashSet;
import java.util.Set;

public class VideoAdapter extends RecyclerView.Adapter<VideoAdapter.VideoViewHolder> {

    private final Context context;
    private final JSONArray videos;
    private final String currentUsername;
    private final Set<String> viewedInSession = new HashSet<>();

    public VideoAdapter(Context context, JSONArray videos, String currentUsername) {
        this.context = context;
        this.videos = videos;
        this.currentUsername = currentUsername;
    }

    @NonNull
    @Override
    public VideoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_video, parent, false);
        return new VideoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VideoViewHolder holder, int position) {
        JSONObject item = videos.optJSONObject(position);
        if (item == null) return;

        final String videoId = item.optString("id", "");
        final String ownerUsername = item.optString("username", "guest");
        final String title = item.optString("title", "بدون عنوان");
        final int views = item.optInt("views", 0);
        final int likesCount = item.optInt("likes_count", 0);
        final int rewardedBatches = item.optInt("rewarded_batches", 0);

        holder.tvTitle.setText(title);
        holder.tvOwner.setText("@" + ownerUsername);
        holder.tvStats.setText("👁 " + views + "  •  ❤ " + likesCount);

        if (currentUsername.equals(ownerUsername)) {
            holder.btnFollow.setVisibility(View.GONE);
        } else {
            holder.btnFollow.setVisibility(View.VISIBLE);
            checkFollowState(holder.btnFollow, ownerUsername);
        }

        if (!videoId.isEmpty() && !viewedInSession.contains(videoId)) {
            viewedInSession.add(videoId);
            recordViewAndReward(videoId, ownerUsername, views, likesCount, rewardedBatches, holder.tvStats);
        }
    }

    private void checkFollowState(Button btnFollow, String ownerUsername) {
        new Thread(() -> {
            try {
                boolean following = Supa.isFollowing(currentUsername, ownerUsername);
                if (context instanceof Activity) {
                    ((Activity) context).runOnUiThread(() -> {
                        btnFollow.setText(following ? "متابَع" : "متابعة");
                        btnFollow.setOnClickListener(v -> toggleFollow(btnFollow, ownerUsername, following));
                    });
                }
            } catch (Exception ignored) {
            }
        }).start();
    }

    private void toggleFollow(Button btnFollow, String ownerUsername, boolean currentlyFollowing) {
        btnFollow.setEnabled(false);
        new Thread(() -> {
            try {
                if (currentlyFollowing) {
                    Supa.unfollowUser(currentUsername, ownerUsername);
                } else {
                    Supa.followUser(currentUsername, ownerUsername);
                }
                boolean newState = !currentlyFollowing;
                if (context instanceof Activity) {
                    ((Activity) context).runOnUiThread(() -> {
                        btnFollow.setEnabled(true);
                        btnFollow.setText(newState ? "متابَع" : "متابعة");
                        btnFollow.setOnClickListener(v -> toggleFollow(btnFollow, ownerUsername, newState));
                    });
                }
            } catch (Exception e) {
                if (context instanceof Activity) {
                    ((Activity) context).runOnUiThread(() -> {
                        btnFollow.setEnabled(true);
                        Toast.makeText(context, "تعذر تحديث المتابعة", Toast.LENGTH_SHORT).show();
                    });
                }
            }
        }).start();
    }

    private void recordViewAndReward(
            String videoId,
            String ownerUsername,
            int views,
            int likesCount,
            int rewardedBatches,
            TextView tvStats
    ) {
        new Thread(() -> {
            try {
                int awardedLamha = Supa.recordRealViewAndCheckReward(
                        videoId, ownerUsername, views, likesCount, rewardedBatches
                );
                if (context instanceof Activity) {
                    ((Activity) context).runOnUiThread(() -> {
                        tvStats.setText("👁 " + (views + 1) + "  •  ❤ " + likesCount);
                        if (awardedLamha > 0) {
                            Toast.makeText(
                                    context,
                                    "مبروك! تم منح @" + ownerUsername + " مكافأة " + awardedLamha + " لمحة",
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    });
                }
            } catch (Exception ignored) {
            }
        }).start();
    }

    @Override
    public int getItemCount() {
        return videos.length();
    }

    static class VideoViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvOwner, tvStats;
        Button btnFollow;

        VideoViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_video_title);
            tvOwner = itemView.findViewById(R.id.tv_video_owner);
            tvStats = itemView.findViewById(R.id.tv_video_stats);
            btnFollow = itemView.findViewById(R.id.btn_follow);
        }
    }
}
