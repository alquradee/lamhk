package com.lamha.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private RecyclerView recyclerVideos;
    private Button btnAllFeed;
    private Button btnFollowingFeed;
    private Button btnSearch;
    private Button btnProfile;

    private boolean followingMode = false;
    private String currentUsername = "guest";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recyclerVideos = findViewById(R.id.recycler_videos);
        btnAllFeed = findViewById(R.id.btn_all_feed);
        btnFollowingFeed = findViewById(R.id.btn_following_feed);
        btnSearch = findViewById(R.id.btn_search);
        btnProfile = findViewById(R.id.btn_profile);

        recyclerVideos.setLayoutManager(new LinearLayoutManager(this));

        btnAllFeed.setOnClickListener(v -> {
            followingMode = false;
            loadFeed();
        });

        btnFollowingFeed.setOnClickListener(v -> {
            followingMode = true;
            loadFeed();
        });

        btnProfile.setOnClickListener(v -> {
            Intent intent = new Intent(this, ProfileActivity.class);
            intent.putExtra("username", currentUsername);
            startActivity(intent);
        });

        btnSearch.setOnClickListener(v -> {
            Intent intent = new Intent(this, SearchActivity.class);
            intent.putExtra("username", currentUsername);
            startActivity(intent);
        });

        loadFeed();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadFeed();
    }

    private void loadFeed() {
        new Thread(() -> {
            try {
                List<String> followingFilter = null;
                if (followingMode) {
                    followingFilter = Supa.getFollowingList(currentUsername);
                }

                String json = Supa.fetchVideos(100, followingFilter);
                JSONArray array = new JSONArray(json);

                runOnUiThread(() -> {
                    if (array.length() == 0 && followingMode) {
                        Toast.makeText(this, "لا توجد فيديوهات من الحسابات التي تتابعها بعد", Toast.LENGTH_SHORT).show();
                    }
                    recyclerVideos.setAdapter(new VideoAdapter(this, array, currentUsername));
                });
            } catch (Exception e) {
                runOnUiThread(() ->
                        Toast.makeText(this, "تعذر تحميل الخلاصة: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
            }
        }).start();
    }
}
