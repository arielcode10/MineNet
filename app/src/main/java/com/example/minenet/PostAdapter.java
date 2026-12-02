package com.example.minenet;

import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class PostAdapter extends RecyclerView.Adapter<PostAdapter.PostViewHolder> {

    private static final String TAG = "PostAdapter";
    private final Context context;
    private final List<PostModel> postList;
    private final FirebaseFirestore db;

    public PostAdapter(Context context, List<PostModel> postList) {
        this.context = context;
        this.postList = postList;
        this.db = FirebaseFirestore.getInstance();
    }

    @NonNull
    @Override
    public PostViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_post, parent, false);
        return new PostViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PostViewHolder holder, int position) {
        PostModel post = postList.get(position);
        holder.tvCaption.setText(post.getCaption() != null ? post.getCaption() : "");

        String authorId = post.getUserId(); // Firebase UID
        String authorName = post.getAuthor_name();
        holder.tvUsername.setText(authorName != null && !authorName.isEmpty() ? authorName : (authorId != null ? authorId : "Player"));

        // Format timestamp
        if (post.getTimestamp() != null) {
            try {
                long timeMillis = Long.parseLong(post.getTimestamp().toString());
                SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
                holder.tvTimestamp.setText(sdf.format(new Date(timeMillis)));
            } catch (Exception e) {
                holder.tvTimestamp.setText(post.getTimestamp().toString());
            }
        } else {
            holder.tvTimestamp.setText("Just now");
        }

        // Load media image if exists
        if (post.getMediaPath() != null && !post.getMediaPath().isEmpty()) {
            holder.ivMedia.setVisibility(View.VISIBLE);
            Object mediaModel = post.getMediaPath().startsWith("http") ? post.getMediaPath() : new File(post.getMediaPath());
            Glide.with(context)
                    .load(mediaModel)
                    .placeholder(R.drawable.minenet)
                    .error(R.drawable.minenet)
                    .into(holder.ivMedia);
        } else {
            holder.ivMedia.setVisibility(View.GONE);
        }

        // Reset avatar to default placeholder first
        holder.ivAvatar.setImageResource(R.drawable.minenet);

        // Fetch author profile info (avatar image and username) from Firestore Users collection using the UID
        if (authorId != null && !authorId.isEmpty()) {
            db.collection("Users").document(authorId).get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            String username = documentSnapshot.getString("username");
                            String profileImagePath = documentSnapshot.getString("profile_image_path");
                            Log.d(TAG, "Found user doc for " + authorId + ": username=" + username + ", path=" + profileImagePath);

                            if (username != null && !username.isEmpty()) {
                                holder.tvUsername.setText(username);
                            }

                            if (profileImagePath != null && !profileImagePath.isEmpty()) {
                                Object avatarModel;
                                if (profileImagePath.startsWith("data:") || profileImagePath.startsWith("http")) {
                                    avatarModel = profileImagePath;
                                } else {
                                    File imgFile = new File(profileImagePath);
                                    avatarModel = imgFile.exists() ? imgFile : R.drawable.minenet;
                                }
                                Glide.with(context)
                                        .load(avatarModel)
                                        .placeholder(R.drawable.minenet)
                                        .error(R.drawable.minenet)
                                        .into(holder.ivAvatar);
                            }
                        } else {
                            Log.d(TAG, "User doc does not exist in 'Users' collection for ID: " + authorId);
                        }
                    })
                    .addOnFailureListener(e -> Log.e(TAG, "Error fetching user doc for " + authorId, e));
        }

        // Disabled clicking on other users' profiles for now
        holder.ivAvatar.setOnClickListener(null);
        holder.tvUsername.setOnClickListener(null);
    }

    @Override
    public int getItemCount() {
        return postList.size();
    }

    public static class PostViewHolder extends RecyclerView.ViewHolder {
        TextView tvUsername, tvCaption, tvTimestamp;
        ImageView ivAvatar, ivMedia;

        public PostViewHolder(@NonNull View itemView) {
            super(itemView);
            tvUsername = itemView.findViewById(R.id.tvPostUsername);
            tvCaption = itemView.findViewById(R.id.tvPostCaption);
            tvTimestamp = itemView.findViewById(R.id.tvPostTimestamp);
            ivAvatar = itemView.findViewById(R.id.ivPostAvatar);
            ivMedia = itemView.findViewById(R.id.ivPostMedia);
        }
    }
}
