package com.example.minenet;

import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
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

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Media extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private RecyclerView recyclerView;
    private PostAdapter postAdapter;
    private List<PostModel> postList;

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

        recyclerView = findViewById(R.id.recyclerViewPosts);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        postList = new ArrayList<>();
        postAdapter = new PostAdapter(this, postList);
        recyclerView.setAdapter(postAdapter);

        View btnAddPost = findViewById(R.id.btnAddPost);
        btnAddPost.setOnClickListener(v -> showAddPostDialog());

        loadPosts();
    }

    private void loadPosts() {
        db.collection("Posts")
                .orderBy("timestamp", Query.Direction.DESCENDING)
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
        String userId = (currentUser != null && currentUser.getEmail() != null) ? currentUser.getEmail() : "Player";

        Map<String, Object> postData = new HashMap<>();
        postData.put("id", userId);
        postData.put("caption", caption);
        postData.put("media_type", postType);
        postData.put("media_path", imagePath);
        postData.put("timestamp", System.currentTimeMillis());

        db.collection("Posts").add(postData)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(this, "Post published successfully!", Toast.LENGTH_SHORT).show();
                    loadPosts();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error publishing post: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    // Fallback to local
                    PostModel localPost = new PostModel();
                    localPost.setCaption(caption);
                    localPost.setPostType(postType);
                    localPost.setMediaPath(imagePath);
                    localPost.setUserId(userId);
                    localPost.setTimestamp(System.currentTimeMillis());
                    postList.add(0, localPost);
                    postAdapter.notifyDataSetChanged();
                });
    }
}
