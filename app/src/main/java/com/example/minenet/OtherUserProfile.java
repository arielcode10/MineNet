package com.example.minenet;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class OtherUserProfile extends AppCompatActivity {

    private FirebaseFirestore db;
    private ImageView ivOtherAvatar;
    private TextView tvOtherUsername, tvOtherBio;

    private RecyclerView rvOtherUserPosts;
    private TextView tvOtherNoPosts;
    private PostAdapter postAdapter;
    private List<PostModel> otherUserPostList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_other_user_profile);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        db = FirebaseFirestore.getInstance();

        ivOtherAvatar = findViewById(R.id.ivOtherAvatar);
        tvOtherUsername = findViewById(R.id.tvOtherUsername);
        tvOtherBio = findViewById(R.id.tvOtherBio);

        rvOtherUserPosts = findViewById(R.id.rvOtherUserPosts);
        tvOtherNoPosts = findViewById(R.id.tvOtherNoPosts);
        otherUserPostList = new ArrayList<>();
        rvOtherUserPosts.setLayoutManager(new LinearLayoutManager(this));
        postAdapter = new PostAdapter(this, otherUserPostList);
        rvOtherUserPosts.setAdapter(postAdapter);

        // Bottom Nav setup
        AppCompatButton btnHome = findViewById(R.id.btnNavHome);
        AppCompatButton btnProfile = findViewById(R.id.btnNavProfile);

        btnHome.setOnClickListener(v -> {
            Intent intent = new Intent(OtherUserProfile.this, Media.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
        });

        btnProfile.setOnClickListener(v -> {
            Intent intent = new Intent(OtherUserProfile.this, UserProfile.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
        });

        String authorId = getIntent().getStringExtra("AUTHOR_ID");
        String authorName = getIntent().getStringExtra("AUTHOR_NAME");

        if (authorName != null && !authorName.isEmpty()) {
            tvOtherUsername.setText(authorName);
        }

        if (authorId != null && !authorId.isEmpty()) {
            loadOtherUserProfile(authorId, authorName);
            loadOtherUserPosts(authorId);
        } else {
            Toast.makeText(this, "User not found", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadOtherUserPosts(String authorId) {
        db.collection("Posts")
                .whereEqualTo("id", authorId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    otherUserPostList.clear();
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        PostModel post = doc.toObject(PostModel.class);
                        post.setDocumentId(doc.getId());
                        otherUserPostList.add(post);
                    }
                    if (otherUserPostList.isEmpty()) {
                        if (tvOtherNoPosts != null) tvOtherNoPosts.setVisibility(View.VISIBLE);
                        if (rvOtherUserPosts != null) rvOtherUserPosts.setVisibility(View.GONE);
                    } else {
                        if (tvOtherNoPosts != null) tvOtherNoPosts.setVisibility(View.GONE);
                        if (rvOtherUserPosts != null) rvOtherUserPosts.setVisibility(View.VISIBLE);
                    }
                    postAdapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error loading posts: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void loadOtherUserProfile(String authorId, String fallbackName) {
        db.collection("Users").document(authorId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String username = documentSnapshot.getString("username");
                        String bio = documentSnapshot.getString("bio");
                        String imagePath = documentSnapshot.getString("profile_image_path");

                        if (username != null && !username.isEmpty()) {
                            tvOtherUsername.setText(username);
                        } else if (fallbackName != null && !fallbackName.isEmpty()) {
                            tvOtherUsername.setText(fallbackName);
                        }

                        if (bio != null && !bio.isEmpty()) {
                            tvOtherBio.setText(bio);
                        } else {
                            tvOtherBio.setText(R.string.no_bio_yet);
                        }

                        if (imagePath != null && !imagePath.isEmpty()) {
                            Object imageModel;
                            if (imagePath.startsWith("data:") || imagePath.startsWith("http")) {
                                imageModel = imagePath;
                            } else {
                                File imgFile = new File(imagePath);
                                imageModel = imgFile.exists() ? imgFile : R.drawable.minenet;
                            }
                            Glide.with(this)
                                    .load(imageModel)
                                    .placeholder(R.drawable.minenet)
                                    .error(R.drawable.minenet)
                                    .into(ivOtherAvatar);
                        }
                    } else if (fallbackName != null && !fallbackName.isEmpty()) {
                        tvOtherUsername.setText(fallbackName);
                    }
                })
                .addOnFailureListener(e -> {
                    if (fallbackName != null && !fallbackName.isEmpty()) {
                        tvOtherUsername.setText(fallbackName);
                    }
                });
    }
}
