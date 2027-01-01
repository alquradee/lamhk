package com.lamha.app;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RecyclerView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;

import org.json.JSONArray;

public class ProfileActivity extends AppCompatActivity {

    private TextView tvUsername;
    private TextView tvBalance;
    private EditText etDisplayName;
    private EditText etBio;
    private EditText etAvatar;
    private Button btnSaveProfile;
    private RecyclerView recyclerUserVideos;

    private String targetUsername;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        targetUsername = getIntent().getStringExtra("username");
        if (targetUsername == null || targetUsername.trim().isEmpty()) {
            targetUsername = "guest";
        }

        tvUsername = findViewById(R.id.tv_username);
        tvBalance = findViewById(R.id.tv_balance);
        etDisplayName = findViewById(R.id.et_display_name);
        etBio = findViewById(R.id.et_bio);
        etAvatar = findViewById(R.id.et_avatar);
        btnSaveProfile = findViewById(R.id.btn_save_profile);
        recyclerUserVideos = findViewById(R.id.recycler_user_videos);

        recyclerUserVideos.setLayoutManager(new GridLayoutManager(this, 3));
        tvUsername.setText("@" + targetUsername);

        btnSaveProfile.setOnClickListener(v -> saveProfile());

        loadProfileAndVideos();
    }

    private void loadProfileAndVideos() {
        new Thread(() -> {
            try {
                Supa.ProfileData profile = Supa.getProfile(targetUsername);
                String videosJson = Supa.fetchUserVideos(targetUsername, 100);
                JSONArray videosArray = new JSONArray(videosJson);

                runOnUiThread(() -> {
                    etDisplayName.setText(profile.displayName);
                    etBio.setText(profile.bio);
                    etAvatar.setText(profile.avatar);
                    tvBalance.setText("رصيد لمحة: " + profile.balance);
                    recyclerUserVideos.setAdapter(new VideoAdapter(this, videosArray, targetUsername));
                });
            } catch (Exception e) {
                runOnUiThread(() ->
                        Toast.makeText(this, "تعذر تحميل الملف الشخصي: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
            }
        }).start();
    }

    private void saveProfile() {
        final String displayName = etDisplayName.getText().toString().trim();
        final String bio = etBio.getText().toString().trim();
        final String avatar = etAvatar.getText().toString().trim();

        if (displayName.isEmpty()) {
            Toast.makeText(this, "اكتب الاسم العربي أولاً", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSaveProfile.setEnabled(false);
        new Thread(() -> {
            try {
                Supa.updateProfile(targetUsername, displayName, bio, avatar);
                runOnUiThread(() -> {
                    btnSaveProfile.setEnabled(true);
                    Toast.makeText(this, "تم حفظ الملف الشخصي بنجاح", Toast.LENGTH_SHORT).show();
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    btnSaveProfile.setEnabled(true);
                    Toast.makeText(this, "فشل الحفظ: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }
}
