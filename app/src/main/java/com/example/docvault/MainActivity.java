package com.example.docvault;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import java.util.concurrent.TimeUnit;
import android.text.Editable;
import android.text.TextWatcher;

public class MainActivity extends AppCompatActivity {

    private TextView tvDocumentCount, tvExpiringCount, tvExpiredCount, tvCategoryCount;
    private LinearLayout documentsContainer;
    private String selectedCategory = "All categories";
    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (SecurityManager.isLockEnabled(this) && !isSessionValid()) { startActivity(new Intent(this, AppLockActivity.class)); finish(); return; }
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        setContentView(R.layout.activity_main);
        WorkManager.getInstance(this).enqueueUniquePeriodicWork("docvault_expiry_check", ExistingPeriodicWorkPolicy.KEEP, new PeriodicWorkRequest.Builder(ExpiryReminderWorker.class, 1, TimeUnit.DAYS).build());

        tvDocumentCount = findViewById(R.id.tvDocumentCount);
        tvExpiringCount = findViewById(R.id.tvExpiringCount);
        tvExpiredCount = findViewById(R.id.tvExpiredCount);
        tvCategoryCount = findViewById(R.id.tvCategoryCount);
        documentsContainer = findViewById(R.id.documentsContainer);
        EditText search = findViewById(R.id.etSearch);
        Spinner filter = findViewById(R.id.spinnerFilterCategory);
        String[] categories = {"All categories", "Personal", "Education", "Vehicle", "Business", "Financial", "Other"};
        filter.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, categories));
        filter.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() { public void onNothingSelected(android.widget.AdapterView<?> p) {} public void onItemSelected(android.widget.AdapterView<?> p, android.view.View v, int pos, long id) { selectedCategory = categories[pos]; loadDocuments(search.getText().toString()); } });
        search.addTextChangedListener(new TextWatcher() { public void beforeTextChanged(CharSequence s,int st,int c,int a){} public void onTextChanged(CharSequence s,int st,int b,int c){ loadDocuments(s.toString()); } public void afterTextChanged(Editable e){} });

        Button btnAddDocument = findViewById(R.id.btnAddDocument);
        Button btnTrash = findViewById(R.id.btnTrash);
        btnAddDocument.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddDocumentActivity.class);
            startActivity(intent);
        });
        btnTrash.setOnClickListener(v -> startActivity(new Intent(this, TrashActivity.class)));
        findViewById(R.id.btnSettings).setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 42);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (SecurityManager.isLockEnabled(this) && !isSessionValid()) { startActivity(new Intent(this, AppLockActivity.class)); finish(); return; }
        loadDocuments();
    }

    private boolean isSessionValid() {
        long unlockedAt = getSharedPreferences("docvault_session", MODE_PRIVATE).getLong("unlocked_at", 0L);
        return unlockedAt > 0 && System.currentTimeMillis() - unlockedAt < SecurityManager.lockDelayMs(this);
    }

    private void loadDocuments() {
        loadDocuments("");
    }
    private void loadDocuments(String query) {
        databaseExecutor.execute(() -> {
            List<Document> documents = DocumentDatabase.getInstance(getApplicationContext()).documentDao().search(query);
            final java.util.ArrayList<Document> visibleDocuments = new java.util.ArrayList<>();
            for (Document d : documents) {
                if (selectedCategory.equals("All categories") || selectedCategory.equals(d.category)) visibleDocuments.add(d);
            }
            runOnUiThread(() -> showDocuments(visibleDocuments));
        });
    }
    private void showDocuments(List<Document> documents) {
        String documentLabel = documents.size() == 1 ? " Document" : " Documents";
        tvDocumentCount.setText(documents.size() + documentLabel);
        tvExpiringCount.setText(countExpiringSoon(documents) + " Expiring Soon");
        int expired = 0; java.util.HashSet<String> categories = new java.util.HashSet<>();
        for (Document d : documents) { if (ExpiryCalculator.status(d.expiryDate) == ExpiryCalculator.Status.EXPIRED) expired++; if (d.category != null && !d.category.trim().isEmpty()) categories.add(d.category); }
        tvExpiredCount.setText(expired + " Expired"); tvCategoryCount.setText(categories.size() + " Categories");
        documentsContainer.removeAllViews();

        if (documents.isEmpty()) {
            TextView emptyMessage = new TextView(this);
            emptyMessage.setText("No documents saved yet.");
            emptyMessage.setTextSize(16);
            emptyMessage.setTextColor(Color.parseColor("#667085"));
            emptyMessage.setPadding(16, 16, 16, 16);
            documentsContainer.addView(emptyMessage);
            return;
        }

        for (Document document : documents) {
            LinearLayout documentCard = new LinearLayout(this);
            documentCard.setOrientation(LinearLayout.VERTICAL);
            documentCard.setPadding(16, 16, 16, 16);
            documentCard.setBackgroundColor(Color.WHITE);

            String issue = document.issueDate == null || document.issueDate.isEmpty()
                    ? "Not set" : document.issueDate;
            String expiry = document.expiryDate == null || document.expiryDate.isEmpty()
                    ? "Not set" : document.expiryDate;

            String lineBreak = System.lineSeparator();
            String details = document.name
                    + lineBreak + document.category
                    + lineBreak + "Issue: " + issue
                    + lineBreak + "Expiry: " + expiry;

            if (document.notes != null && !document.notes.isEmpty()) {
                details += lineBreak + "Notes: " + document.notes;
            }

            if (document.fileUri != null && !document.fileUri.isEmpty()) {
                String fileType = getContentResolver().getType(Uri.parse(document.fileUri));
                details += lineBreak + "File attached";
                if (fileType != null) {
                    details += lineBreak + "File type: " + fileType;
                }
            }

            TextView detailsView = new TextView(this);
            detailsView.setText(details);
            detailsView.setTextSize(16);
            detailsView.setTextColor(Color.parseColor("#172B4D"));

            LinearLayout actionsRow = new LinearLayout(this);
            actionsRow.setOrientation(LinearLayout.HORIZONTAL);

            Button editButton = new Button(this);
            editButton.setText("Edit");
            editButton.setAllCaps(false);
            editButton.setOnClickListener(v -> openEdit(document.id));

            Button deleteButton = new Button(this);
            deleteButton.setText("Delete");
            deleteButton.setAllCaps(false);
            deleteButton.setOnClickListener(v -> confirmDelete(document));

            actionsRow.addView(editButton, new LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
            ));

            LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
            );
            deleteParams.setMargins(8, 0, 0, 0);
            actionsRow.addView(deleteButton, deleteParams);

            if (document.fileUri != null && !document.fileUri.isEmpty()) {
                Button openFileButton = new Button(this);
                openFileButton.setText("Open File");
                openFileButton.setAllCaps(false);
                openFileButton.setOnClickListener(v -> openViewer(document.id));

                LinearLayout.LayoutParams openFileParams = new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                );
                openFileParams.setMargins(8, 0, 0, 0);
                actionsRow.addView(openFileButton, openFileParams);
            }

            documentCard.addView(detailsView);
            documentCard.setOnClickListener(v -> openViewer(document.id));
            documentCard.addView(actionsRow);

            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            cardParams.setMargins(0, 0, 0, 12);
            documentsContainer.addView(documentCard, cardParams);
        }
    }

    private void openViewer(int id) { Intent view = new Intent(this, DocumentViewerActivity.class); view.putExtra("document_id", id); startActivity(view); }

    private void openFile(String fileUri) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(Uri.parse(fileUri), "*/*");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(intent);
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(this, "No app can open this file", Toast.LENGTH_SHORT).show();
        }
    }

    private int countExpiringSoon(List<Document> documents) {
        LocalDate today = LocalDate.now();
        LocalDate thirtyDaysFromToday = today.plusDays(30);
        int count = 0;

        for (Document document : documents) {
            if (document.expiryDate == null || document.expiryDate.isEmpty()) {
                continue;
            }

            try {
                LocalDate expiryDate = LocalDate.parse(document.expiryDate);
                if (!expiryDate.isBefore(today)
                        && !expiryDate.isAfter(thirtyDaysFromToday)) {
                    count++;
                }
            } catch (DateTimeParseException ignored) {
            }
        }

        return count;
    }

    private void openEdit(int documentId) {
        Intent intent = new Intent(this, AddDocumentActivity.class);
        intent.putExtra("document_id", documentId);
        startActivity(intent);
    }

    private void confirmDelete(Document document) {
        new AlertDialog.Builder(this)
                .setTitle("Delete document?")
                .setMessage("Remove " + document.name + "?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    databaseExecutor.execute(() -> {
                        DocumentDatabase.getInstance(getApplicationContext())
                                .documentDao()
                                .setTrashed(document.id, true);

                        runOnUiThread(() -> {
                            Toast.makeText(this, "Document moved to Trash", Toast.LENGTH_SHORT).show();
                            loadDocuments();
                        });
                    });
                })
                .show();
    }

    @Override
    protected void onDestroy() {
        databaseExecutor.shutdown();
        super.onDestroy();
    }
}






