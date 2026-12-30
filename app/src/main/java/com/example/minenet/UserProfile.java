package com.example.minenet;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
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

public class UserProfile extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private SharedPreferences sharedPreferences;
    private static final String PREF_NAME = "MineNetPrefs";
    private static final String KEY_LOGGED_IN_USER = "logged_in_user";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_BIO = "bio";
    private static final String KEY_IMAGE_PATH = "profile_image_path";

    private TextView nameTextView;
    private TextView emailTextView;
    private TextView bioTextView;
    private ImageView profileImageView;

    private RecyclerView rvUserPosts;
    private TextView tvNoPosts;
    private PostAdapter postAdapter;
    private List<PostModel> userPostList;

    private ActivityResultLauncher<String> mGetContent;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_user_profile);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        sharedPreferences = getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);

        nameTextView = findViewById(R.id.textView);
        emailTextView = findViewById(R.id.textView2);
        bioTextView = findViewById(R.id.textViewBio);
        profileImageView = findViewById(R.id.imageView2);
        View editProfileButton = findViewById(R.id.btnEditProfile);
        View logoutButton = findViewById(R.id.button);

        // Posts RecyclerView setup
        rvUserPosts = findViewById(R.id.rvUserPosts);
        tvNoPosts = findViewById(R.id.tvNoPosts);
        userPostList = new ArrayList<>();
        rvUserPosts.setLayoutManager(new LinearLayoutManager(this));
        postAdapter = new PostAdapter(this, userPostList);
        rvUserPosts.setAdapter(postAdapter);

        // Bottom Navigation setup
        AppCompatButton btnHome = findViewById(R.id.btnNavHome);

        btnHome.setOnClickListener(v -> {
            Intent intent = new Intent(UserProfile.this, Media.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
        });

        // Register image picker launcher
        mGetContent = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) {
                saveProfilePictureAsBase64(uri);
            }
        });

        loadUserProfile();
        loadUserPosts();

        profileImageView.setOnClickListener(v -> mGetContent.launch("image/*"));
        editProfileButton.setOnClickListener(v -> showEditProfileDialog());

        logoutButton.setOnClickListener(v -> {
            if (mAuth != null) {
                mAuth.signOut();
            }
            sharedPreferences.edit().remove(KEY_LOGGED_IN_USER).remove(KEY_USERNAME).remove(KEY_BIO).remove(KEY_IMAGE_PATH).apply();
            Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();

            Intent intent = new Intent(UserProfile.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadUserProfile();
        loadUserPosts();
    }

    private void loadUserPosts() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            if (tvNoPosts != null) tvNoPosts.setVisibility(View.VISIBLE);
            if (rvUserPosts != null) rvUserPosts.setVisibility(View.GONE);
            return;
        }
        String currentUid = currentUser.getUid();

        db.collection("Posts")
                .whereEqualTo("id", currentUid)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    userPostList.clear();
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        PostModel post = doc.toObject(PostModel.class);
                        post.setDocumentId(doc.getId());
                        userPostList.add(post);
                    }
                    if (userPostList.isEmpty()) {
                        if (tvNoPosts != null) tvNoPosts.setVisibility(View.VISIBLE);
                        if (rvUserPosts != null) rvUserPosts.setVisibility(View.GONE);
                    } else {
                        if (tvNoPosts != null) tvNoPosts.setVisibility(View.GONE);
                        if (rvUserPosts != null) rvUserPosts.setVisibility(View.VISIBLE);
                    }
                    postAdapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error loading posts: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void loadUserProfile() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        String userEmail = (currentUser != null && currentUser.getEmail() != null)
                ? currentUser.getEmail()
                : sharedPreferences.getString(KEY_LOGGED_IN_USER, "player@minenet.com");

        emailTextView.setText(userEmail);

        String docId = (currentUser != null) ? currentUser.getUid() : "profile";

        db.collection("Users").document(docId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String username = documentSnapshot.getString("username");
                        String bio = documentSnapshot.getString("bio");
                        String imagePath = documentSnapshot.getString("profile_image_path");

                        if (username != null && !username.isEmpty()) {
                            nameTextView.setText(username);
                        }
                        if (bio != null && !bio.isEmpty()) {
                            bioTextView.setText(bio);
                        } else {
                            bioTextView.setText(R.string.no_bio_yet);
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
                                    .into(profileImageView);
                        }
                    } else {
                        loadLocalProfile(userEmail);
                    }
                })
                .addOnFailureListener(e -> loadLocalProfile(userEmail));
    }

    private void loadLocalProfile(String userEmail) {
        String savedUsername = sharedPreferences.getString(KEY_USERNAME, null);
        String savedBio = sharedPreferences.getString(KEY_BIO, null);
        String savedImage = sharedPreferences.getString(KEY_IMAGE_PATH, null);

        if (savedUsername != null && !savedUsername.isEmpty()) {
            nameTextView.setText(savedUsername);
        } else {
            nameTextView.setText("Player Profile");
        }

        if (savedBio != null && !savedBio.isEmpty()) {
            bioTextView.setText(savedBio);
        } else {
            bioTextView.setText(R.string.no_bio_yet);
        }

        if (savedImage != null && !savedImage.isEmpty()) {
            Object imageModel;
            if (savedImage.startsWith("data:") || savedImage.startsWith("http")) {
                imageModel = savedImage;
            } else {
                File imgFile = new File(savedImage);
                imageModel = imgFile.exists() ? imgFile : R.drawable.minenet;
            }
            Glide.with(this)
                    .load(imageModel)
                    .placeholder(R.drawable.minenet)
                    .into(profileImageView);
        }
    }

    private void saveProfilePictureAsBase64(Uri imageUri) {
        try (InputStream inputStream = getContentResolver().openInputStream(imageUri)) {
            if (inputStream == null) return;
            ByteArrayOutputStream byteBuffer = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int len;
            while ((len = inputStream.read(buffer)) != -1) {
                byteBuffer.write(buffer, 0, len);
            }
            byte[] imageBytes = byteBuffer.toByteArray();
            String base64Image = Base64.encodeToString(imageBytes, Base64.DEFAULT);
            String dataUri = "data:image/jpeg;base64," + base64Image;

            sharedPreferences.edit().putString(KEY_IMAGE_PATH, dataUri).apply();
            updateProfileImagePathInFirestore(dataUri);

            Glide.with(this)
                    .load(dataUri)
                    .placeholder(R.drawable.minenet)
                    .into(profileImageView);

            Toast.makeText(this, "Profile picture saved & synced to cloud!", Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            Toast.makeText(this, "Failed to encode image: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void updateProfileImagePathInFirestore(String dataUri) {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) return;

        String uid = currentUser.getUid();
        db.collection("Users").document(uid).update("profile_image_path", dataUri)
                .addOnSuccessListener(aVoid -> loadUserProfile())
                .addOnFailureListener(e -> {
                    Map<String, Object> userData = new HashMap<>();
                    userData.put("id", uid);
                    userData.put("username", nameTextView.getText().toString());
                    userData.put("bio", bioTextView.getText().toString());
                    userData.put("profile_image_path", dataUri);

                    db.collection("Users").document(uid).set(userData);
                });
    }

    private void showEditProfileDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_edit_profile, null);
        builder.setView(dialogView);

        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        final EditText usernameInput = dialogView.findViewById(R.id.etProfileUsername);
        final EditText bioInput = dialogView.findViewById(R.id.etProfileBio);
        View btnCancel = dialogView.findViewById(R.id.btnProfileCancel);
        View btnSave = dialogView.findViewById(R.id.btnProfileSave);

        String currentUsername = nameTextView.getText().toString();
        if (!currentUsername.equals("Player Profile")) {
            usernameInput.setText(currentUsername);
        }
        String currentBio = bioTextView.getText().toString();
        if (!currentBio.equals(getString(R.string.no_bio_yet))) {
            bioInput.setText(currentBio);
        }

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSave.setOnClickListener(v -> {
            String newUsername = usernameInput.getText().toString().trim();
            String newBio = bioInput.getText().toString().trim();

            if (!newUsername.isEmpty()) {
                saveProfileToFirebase(newUsername, newBio);
                dialog.dismiss();
            } else {
                Toast.makeText(this, "Username cannot be empty", Toast.LENGTH_SHORT).show();
            }
        });

        dialog.show();
    }

    private void saveProfileToFirebase(String username, String bio) {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        sharedPreferences.edit()
                .putString(KEY_USERNAME, username)
                .putString(KEY_BIO, bio)
                .apply();

        String uid = (currentUser != null) ? currentUser.getUid() : "local_user";
        String existingImage = sharedPreferences.getString(KEY_IMAGE_PATH, "");

        Map<String, Object> userData = new HashMap<>();
        userData.put("id", uid);
        userData.put("username", username);
        userData.put("bio", bio);
        userData.put("profile_image_path", existingImage);

        if (currentUser != null) {
            db.collection("Users").document(uid).set(userData)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(this, "Profile saved to Firestore!", Toast.LENGTH_SHORT).show();
                        loadUserProfile();
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "Saved locally (Firestore error: " + e.getMessage() + ")", Toast.LENGTH_LONG).show();
                        loadUserProfile();
                    });
        } else {
            Toast.makeText(this, "Saved locally!", Toast.LENGTH_SHORT).show();
            loadUserProfile();
        }
    }
}
