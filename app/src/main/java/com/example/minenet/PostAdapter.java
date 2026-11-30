package com.example.minenet;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.io.File;
import java.util.List;

public class PostAdapter extends RecyclerView.Adapter<PostAdapter.PostViewHolder> {

    private Context context;
    private List<PostModel> postList;

    public PostAdapter(Context context, List<PostModel> postList) {
        this.context = context;
        this.postList = postList;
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
        holder.tvCaption.setText(post.getCaption());
        holder.tvUsername.setText(post.getUserId() != null ? post.getUserId() : "Player");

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
    }

    @Override
    public int getItemCount() {
        return postList.size();
    }

    public static class PostViewHolder extends RecyclerView.ViewHolder {
        TextView tvUsername, tvCaption;
        ImageView ivAvatar, ivMedia;

        public PostViewHolder(@NonNull View itemView) {
            super(itemView);
            tvUsername = itemView.findViewById(R.id.tvPostUsername);
            tvCaption = itemView.findViewById(R.id.tvPostCaption);
            ivAvatar = itemView.findViewById(R.id.ivPostAvatar);
            ivMedia = itemView.findViewById(R.id.ivPostMedia);
        }
    }
}
