package com.lamha.app;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;

public class SearchActivity extends AppCompatActivity {

    private EditText etQuery;
    private Button btnDoSearch;
    private RecyclerView recyclerResults;
    private String currentUsername;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);

        currentUsername = getIntent().getStringExtra("username");
        if (currentUsername == null) currentUsername = "guest";

        etQuery = findViewById(R.id.et_search_query);
        btnDoSearch = findViewById(R.id.btn_do_search);
        recyclerResults = findViewById(R.id.recycler_search_results);
        recyclerResults.setLayoutManager(new LinearLayoutManager(this));

        btnDoSearch.setOnClickListener(v -> runSearch());
    }

    private void runSearch() {
        final String q = etQuery.getText().toString().trim();
        if (q.isEmpty()) {
            Toast.makeText(this, "اكتب كلمة للبحث", Toast.LENGTH_SHORT).show();
            return;
        }

        new Thread(() -> {
            try {
                String json = Supa.searchVideos(q);
                JSONArray results = new JSONArray(json);

                runOnUiThread(() -> {
                    if (results.length() == 0) {
                        Toast.makeText(this, "لا توجد نتائج مطابقة", Toast.LENGTH_SHORT).show();
                    }
                    recyclerResults.setAdapter(new VideoAdapter(this, results, currentUsername));
                });
            } catch (Exception e) {
                runOnUiThread(() ->
                        Toast.makeText(this, "خطأ في البحث: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
            }
        }).start();
    }
}
