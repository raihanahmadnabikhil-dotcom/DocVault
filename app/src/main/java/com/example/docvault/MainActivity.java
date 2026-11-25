package com.example.docvault;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.Button;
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

public class MainActivity extends AppCompatActivity {

    private TextView tvDocumentCount, tvExpiringCount;
    private LinearLayout documentsContainer;
    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvDocumentCount = findViewById(R.id.tvDocumentCount);
        tvExpiringCount = findViewById(R.id.tvExpiringCount);
        documentsContainer = findViewById(R.id.documentsContainer);

        Button btnAddDocument = findViewById(R.id.btnAddDocument);
        btnAddDocument.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddDocumentActivity.class);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDocuments();
    }

    private void loadDocuments() {
        databaseExecutor.execute(() -> {
            List<Document> documents = DocumentDatabase
                    .getInstance(getApplicationContext())
                    .documentDao()
                    .getAll();

            runOnUiThread(() -> showDocuments(documents));
        });
    }

    private void showDocuments(List<Document> documents) {
        String documentLabel = documents.size() == 1 ? " Document" : " Documents";
        tvDocumentCount.setText(documents.size() + documentLabel);
        tvExpiringCount.setText(countExpiringSoon(documents) + " Expiring Soon");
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
                openFileButton.setOnClickListener(v -> openFile(document.fileUri));

                LinearLayout.LayoutParams openFileParams = new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                );
                openFileParams.setMargins(8, 0, 0, 0);
                actionsRow.addView(openFileButton, openFileParams);
            }

            documentCard.addView(detailsView);
            documentCard.addView(actionsRow);

            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            cardParams.setMargins(0, 0, 0, 12);
            documentsContainer.addView(documentCard, cardParams);
        }
    }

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
                                .delete(document);

                        runOnUiThread(() -> {
                            Toast.makeText(this, "Document deleted", Toast.LENGTH_SHORT).show();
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