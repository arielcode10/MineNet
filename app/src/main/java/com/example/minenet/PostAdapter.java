package com.example.minenet;

import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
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

        // Show edit/delete options button only if the current user is the author
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        String currentUid = (currentUser != null) ? currentUser.getUid() : "";

        if (authorId != null && authorId.equals(currentUid)) {
            holder.ivPostMore.setVisibility(View.VISIBLE);
            holder.ivPostMore.setOnClickListener(v -> showPostPopupMenu(holder.ivPostMore, post, holder.getBindingAdapterPosition()));
        } else {
            holder.ivPostMore.setVisibility(View.GONE);
            holder.ivPostMore.setOnClickListener(null);
        }

        // Load media images
        List<String> mediaPaths = post.getMediaPaths();
        if (mediaPaths != null && mediaPaths.size() > 1) {
            holder.ivMedia.setVisibility(View.GONE);
            holder.rvMediaList.setVisibility(View.VISIBLE);

            PostImageAdapter mediaAdapter = new PostImageAdapter(context, mediaPaths, false);
            holder.rvMediaList.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false));
            holder.rvMediaList.setAdapter(mediaAdapter);
        } else if (mediaPaths != null && mediaPaths.size() == 1) {
            holder.rvMediaList.setVisibility(View.GONE);
            holder.ivMedia.setVisibility(View.VISIBLE);

            String mediaPath = mediaPaths.get(0);
            Object mediaModel;
            if (mediaPath.startsWith("data:") || mediaPath.startsWith("http") || mediaPath.startsWith("content:")) {
                mediaModel = mediaPath;
            } else {
                File imgFile = new File(mediaPath);
                mediaModel = imgFile.exists() ? imgFile : R.drawable.minenet;
            }

            Glide.with(context)
                    .load(mediaModel)
                    .placeholder(R.drawable.minenet)
                    .error(R.drawable.minenet)
                    .into(holder.ivMedia);
        } else {
            holder.ivMedia.setVisibility(View.GONE);
            holder.rvMediaList.setVisibility(View.GONE);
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

        // Link to UserProfile or OtherUserProfile screen when clicking avatar or username
        View.OnClickListener profileClickListener = v -> {
            if (authorId != null && authorId.equals(currentUid)) {
                Intent intent = new Intent(context, UserProfile.class);
                context.startActivity(intent);
            } else if (authorId != null && !authorId.isEmpty()) {
                Intent intent = new Intent(context, OtherUserProfile.class);
                intent.putExtra("AUTHOR_ID", authorId);
                intent.putExtra("AUTHOR_NAME", authorName);
                context.startActivity(intent);
            }
        };

        holder.ivAvatar.setOnClickListener(profileClickListener);
        holder.tvUsername.setOnClickListener(profileClickListener);
    }

    private void showPostPopupMenu(View anchor, PostModel post, int position) {
        PopupMenu popupMenu = new PopupMenu(context, anchor);
        popupMenu.getMenu().add(0, 1, 0, context.getString(R.string.edit_post));
        popupMenu.getMenu().add(0, 2, 1, context.getString(R.string.delete_post));

        popupMenu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) {
                showEditPostDialog(post, position);
                return true;
            } else if (item.getItemId() == 2) {
                showDeletePostConfirmation(post, position);
                return true;
            }
            return false;
        });
        popupMenu.show();
    }

    private void showEditPostDialog(PostModel post, int position) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_edit_post, null);
        builder.setView(dialogView);

        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        EditText etCaption = dialogView.findViewById(R.id.etEditPostCaption);
        View btnCancel = dialogView.findViewById(R.id.btnEditPostCancel);
        View btnSave = dialogView.findViewById(R.id.btnEditPostSave);

        if (post.getCaption() != null) {
            etCaption.setText(post.getCaption());
        }

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSave.setOnClickListener(v -> {
            String newCaption = etCaption.getText().toString().trim();
            if (newCaption.isEmpty()) {
                Toast.makeText(context, "Caption cannot be empty", Toast.LENGTH_SHORT).show();
                return;
            }

            String docId = post.getDocumentId();
            if (docId == null || docId.isEmpty()) {
                docId = post.getId();
            }

            if (docId != null && !docId.isEmpty()) {
                db.collection("Posts").document(docId)
                        .update("caption", newCaption)
                        .addOnSuccessListener(aVoid -> {
                            post.setCaption(newCaption);
                            notifyItemChanged(position);
                            Toast.makeText(context, "Post updated successfully", Toast.LENGTH_SHORT).show();
                            dialog.dismiss();
                        })
                        .addOnFailureListener(e -> {
                            Toast.makeText(context, "Failed to update post: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        });
            } else {
                Toast.makeText(context, "Unable to update post: missing document ID", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            }
        });

        dialog.show();
    }

    private void showDeletePostConfirmation(PostModel post, int position) {
        new AlertDialog.Builder(context)
                .setTitle(R.string.delete_post)
                .setMessage(R.string.delete_post_confirm)
                .setPositiveButton(R.string.delete_post, (dialog, which) -> {
                    String docId = post.getDocumentId();
                    if (docId == null || docId.isEmpty()) {
                        docId = post.getId();
                    }
                    if (docId != null && !docId.isEmpty()) {
                        db.collection("Posts").document(docId)
                                .delete()
                                .addOnSuccessListener(aVoid -> {
                                    if (position >= 0 && position < postList.size()) {
                                        postList.remove(position);
                                        notifyItemRemoved(position);
                                        notifyItemRangeChanged(position, postList.size());
                                    }
                                    Toast.makeText(context, "Post deleted", Toast.LENGTH_SHORT).show();
                                })
                                .addOnFailureListener(e -> {
                                    Toast.makeText(context, "Failed to delete post: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                });
                    } else {
                        Toast.makeText(context, "Unable to delete post: missing document ID", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    public int getItemCount() {
        return postList.size();
    }

    public static class PostViewHolder extends RecyclerView.ViewHolder {
        TextView tvUsername, tvCaption, tvTimestamp;
        ImageView ivAvatar, ivMedia, ivPostMore;
        RecyclerView rvMediaList;

        public PostViewHolder(@NonNull View itemView) {
            super(itemView);
            tvUsername = itemView.findViewById(R.id.tvPostUsername);
            tvCaption = itemView.findViewById(R.id.tvPostCaption);
            tvTimestamp = itemView.findViewById(R.id.tvPostTimestamp);
            ivAvatar = itemView.findViewById(R.id.ivPostAvatar);
            ivMedia = itemView.findViewById(R.id.ivPostMedia);
            ivPostMore = itemView.findViewById(R.id.ivPostMore);
            rvMediaList = itemView.findViewById(R.id.rvPostMediaList);
        }
    }
}
