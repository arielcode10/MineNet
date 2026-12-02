package com.example.minenet;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Media extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private SharedPreferences sharedPreferences;
    private PostAdapter postAdapter;
    private List<PostModel> postList;
    private ImageView ivToolbarProfile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_media);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        sharedPreferences = getSharedPreferences("MineNetPrefs", Context.MODE_PRIVATE);

        RecyclerView recyclerView = findViewById(R.id.recyclerViewPosts);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        postList = new ArrayList<>();
        postAdapter = new PostAdapter(this, postList);
        recyclerView.setAdapter(postAdapter);

        View btnAddPost = findViewById(R.id.btnAddPost);
        btnAddPost.setOnClickListener(v -> showAddPostDialog());

        ivToolbarProfile = findViewById(R.id.ivToolbarProfile);
        ivToolbarProfile.setOnClickListener(v -> {
            Intent intent = new Intent(Media.this, UserProfile.class);
            startActivity(intent);
        });

        loadToolbarProfilePicture();
        loadPosts();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadToolbarProfilePicture();
        loadPosts();
    }

    private void loadToolbarProfilePicture() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        String docId = (currentUser != null) ? currentUser.getUid() : "profile";

        db.collection("Users").document(docId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String imagePath = documentSnapshot.getString("profile_image_path");
                        if (imagePath != null && !imagePath.isEmpty()) {
                            Object imageModel = imagePath.startsWith("http") ? imagePath : new File(imagePath);
                            Glide.with(this)
                                    .load(imageModel)
                                    .placeholder(R.drawable.minenet)
                                    .error(R.drawable.minenet)
                                    .into(ivToolbarProfile);
                            return;
                        }
                    }
                    // Fallback to local shared preferences
                    String savedImage = sharedPreferences.getString("profile_image_path", null);
                    if (savedImage != null && !savedImage.isEmpty()) {
                        Object imageModel = savedImage.startsWith("http") ? savedImage : new File(savedImage);
                        Glide.with(this)
                                .load(imageModel)
                                .placeholder(R.drawable.minenet)
                                .into(ivToolbarProfile);
                    } else {
                        ivToolbarProfile.setImageDrawable(null);
                    }
                })
                .addOnFailureListener(e -> ivToolbarProfile.setImageDrawable(null));
    }

    private void loadPosts() {
        db.collection("Posts")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    postList.clear();
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        PostModel post = doc.toObject(PostModel.class);
                        post.setId(doc.getId());
                        postList.add(post);
                    }
                    postAdapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to load posts: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void showAddPostDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Create New Post");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 10);

        final EditText captionInput = new EditText(this);
        captionInput.setHint("Caption");
        captionInput.setInputType(InputType.TYPE_CLASS_TEXT);
        layout.addView(captionInput);

        final EditText typeInput = new EditText(this);
        typeInput.setHint("Post Type (e.g. text / image)");
        typeInput.setText("image");
        layout.addView(typeInput);

        final EditText imagePathInput = new EditText(this);
        imagePathInput.setHint("Image URL or Path (optional)");
        layout.addView(imagePathInput);

        builder.setView(layout);

        builder.setPositiveButton("Post", (dialog, which) -> {
            String caption = captionInput.getText().toString().trim();
            String postType = typeInput.getText().toString().trim();
            String imagePath = imagePathInput.getText().toString().trim();

            if (caption.isEmpty()) {
                Toast.makeText(this, "Caption cannot be empty", Toast.LENGTH_SHORT).show();
                return;
            }

            savePostToFirestore(caption, postType, imagePath);
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void savePostToFirestore(String caption, String postType, String imagePath) {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        String uid = (currentUser != null) ? currentUser.getUid() : "local_user";
        String authorName = (currentUser != null && currentUser.getEmail() != null) ? currentUser.getEmail() : "Player";
        String postId = "post_" + System.currentTimeMillis();

        Map<String, Object> postData = new HashMap<>();
        postData.put("id", uid);
        postData.put("author_name", authorName);
        postData.put("caption", caption);
        postData.put("media_type", postType);
        postData.put("media_path", imagePath);
        postData.put("post_id", postId);
        postData.put("timestamp", String.valueOf(System.currentTimeMillis()));

        db.collection("Posts").add(postData)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(this, "Post published successfully!", Toast.LENGTH_SHORT).show();
                    loadPosts();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error publishing post: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    PostModel localPost = new PostModel();
                    localPost.setCaption(caption);
                    localPost.setMedia_type(postType);
                    localPost.setMedia_path(imagePath);
                    localPost.setId(uid);
                    localPost.setAuthor_name(authorName);
                    localPost.setPost_id(postId);
                    localPost.setTimestamp(String.valueOf(System.currentTimeMillis()));
                    postList.add(0, localPost);
                    postAdapter.notifyDataSetChanged();
                });
    }
}
