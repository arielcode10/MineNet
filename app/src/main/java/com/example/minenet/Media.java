package com.example.minenet;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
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

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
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

    private ActivityResultLauncher<String> mGetMultipleImages;
    private final List<String> selectedImagePaths = new ArrayList<>();
    private PostImageAdapter selectedImageAdapter;
    private RecyclerView rvSelectedPhotos;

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

        // Bottom Navigation setup
        AppCompatButton btnHome = findViewById(R.id.btnNavHome);
        AppCompatButton btnProfile = findViewById(R.id.btnNavProfile);

        btnProfile.setOnClickListener(v -> {
            Intent intent = new Intent(Media.this, UserProfile.class);
            startActivity(intent);
        });

        ivToolbarProfile = findViewById(R.id.ivToolbarProfile);
        ivToolbarProfile.setOnClickListener(v -> {
            Intent intent = new Intent(Media.this, UserProfile.class);
            startActivity(intent);
        });

        // Register multi-photo picker launcher
        mGetMultipleImages = registerForActivityResult(new ActivityResultContracts.GetMultipleContents(), uris -> {
            if (uris != null && !uris.isEmpty()) {
                for (Uri uri : uris) {
                    String base64Uri = convertUriToBase64(uri);
                    if (base64Uri != null) {
                        selectedImagePaths.add(base64Uri);
                    }
                }
                if (selectedImageAdapter != null) {
                    selectedImageAdapter.notifyDataSetChanged();
                }
                if (rvSelectedPhotos != null) {
                    rvSelectedPhotos.setVisibility(selectedImagePaths.isEmpty() ? View.GONE : View.VISIBLE);
                }
            }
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

    private String convertUriToBase64(Uri uri) {
        if (uri == null) return null;
        try (InputStream inputStream = getContentResolver().openInputStream(uri)) {
            if (inputStream == null) return uri.toString();
            ByteArrayOutputStream byteBuffer = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int len;
            while ((len = inputStream.read(buffer)) != -1) {
                byteBuffer.write(buffer, 0, len);
            }
            byte[] imageBytes = byteBuffer.toByteArray();
            String base64Image = Base64.encodeToString(imageBytes, Base64.DEFAULT);
            return "data:image/jpeg;base64," + base64Image;
        } catch (Exception e) {
            return uri.toString();
        }
    }

    private void loadToolbarProfilePicture() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        String docId = (currentUser != null) ? currentUser.getUid() : "profile";

        db.collection("Users").document(docId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String imagePath = documentSnapshot.getString("profile_image_path");
                        if (imagePath != null && !imagePath.isEmpty()) {
                            Object imageModel = imagePath.startsWith("data:") || imagePath.startsWith("http") ? imagePath : new File(imagePath);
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
                        Object imageModel = savedImage.startsWith("data:") || savedImage.startsWith("http") ? savedImage : new File(savedImage);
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
                        post.setDocumentId(doc.getId());
                        postList.add(post);
                    }
                    postAdapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to load posts: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void showAddPostDialog() {
        selectedImagePaths.clear();

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_post, null);
        builder.setView(dialogView);

        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        Spinner spinnerFormat = dialogView.findViewById(R.id.spinnerPostFormat);
        EditText etCaption = dialogView.findViewById(R.id.etAddPostCaption);
        LinearLayout layoutMediaSection = dialogView.findViewById(R.id.layoutMediaSection);
        View btnSelectPhotos = dialogView.findViewById(R.id.btnSelectPhotos);
        rvSelectedPhotos = dialogView.findViewById(R.id.rvSelectedPhotos);
        EditText etImageUrl = dialogView.findViewById(R.id.etAddPostImageUrl);
        View btnCancel = dialogView.findViewById(R.id.btnAddPostCancel);
        View btnSubmit = dialogView.findViewById(R.id.btnAddPostSubmit);

        // Format selection list adapter
        String[] formats = new String[]{
                getString(R.string.format_text),
                getString(R.string.format_photo),
                getString(R.string.format_video),
                getString(R.string.format_build)
        };
        ArrayAdapter<String> formatAdapter = new ArrayAdapter<>(this, R.layout.spinner_item, formats);
        formatAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spinnerFormat.setAdapter(formatAdapter);
        spinnerFormat.setSelection(1); // Default to Photo(s)

        spinnerFormat.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position == 0) { // Text only format
                    layoutMediaSection.setVisibility(View.GONE);
                } else {
                    layoutMediaSection.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Setup horizontal recycler view for previewing selected photos
        rvSelectedPhotos.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        selectedImageAdapter = new PostImageAdapter(this, selectedImagePaths, true);
        selectedImageAdapter.setOnImageRemoveListener(position -> {
            if (position >= 0 && position < selectedImagePaths.size()) {
                selectedImagePaths.remove(position);
                selectedImageAdapter.notifyDataSetChanged();
                rvSelectedPhotos.setVisibility(selectedImagePaths.isEmpty() ? View.GONE : View.VISIBLE);
            }
        });
        rvSelectedPhotos.setAdapter(selectedImageAdapter);

        btnSelectPhotos.setOnClickListener(v -> mGetMultipleImages.launch("image/*"));

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSubmit.setOnClickListener(v -> {
            String caption = etCaption.getText().toString().trim();
            int selectedPosition = spinnerFormat.getSelectedItemPosition();
            String postType;
            switch (selectedPosition) {
                case 0:
                    postType = "text";
                    break;
                case 2:
                    postType = "video";
                    break;
                case 3:
                    postType = "build";
                    break;
                default:
                    postType = "image";
                    break;
            }

            String imageUrlInput = etImageUrl.getText().toString().trim();

            if (caption.isEmpty()) {
                Toast.makeText(this, "Caption cannot be empty", Toast.LENGTH_SHORT).show();
                return;
            }

            List<String> finalMediaPaths = new ArrayList<>(selectedImagePaths);
            if (!imageUrlInput.isEmpty()) {
                finalMediaPaths.add(imageUrlInput);
            }

            savePostToFirestore(caption, postType, finalMediaPaths);
            dialog.dismiss();
        });

        dialog.show();
    }

    private void savePostToFirestore(String caption, String postType, List<String> mediaPaths) {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        String uid = (currentUser != null) ? currentUser.getUid() : "local_user";
        String authorName = (currentUser != null && currentUser.getEmail() != null) ? currentUser.getEmail() : "Player";
        String postId = "post_" + System.currentTimeMillis();

        String primaryMediaPath = (mediaPaths != null && !mediaPaths.isEmpty()) ? mediaPaths.get(0) : "";

        Map<String, Object> postData = new HashMap<>();
        postData.put("id", uid);
        postData.put("author_name", authorName);
        postData.put("caption", caption);
        postData.put("media_type", postType);
        postData.put("media_path", primaryMediaPath);
        postData.put("media_paths", mediaPaths);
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
                    localPost.setMedia_path(primaryMediaPath);
                    localPost.setMedia_paths(mediaPaths);
                    localPost.setId(uid);
                    localPost.setAuthor_name(authorName);
                    localPost.setPost_id(postId);
                    localPost.setTimestamp(String.valueOf(System.currentTimeMillis()));
                    postList.add(0, localPost);
                    postAdapter.notifyDataSetChanged();
                });
    }
}
