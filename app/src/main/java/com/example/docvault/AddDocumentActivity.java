package com.example.docvault;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.graphics.Bitmap;
import android.os.Environment;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AddDocumentActivity extends AppCompatActivity {

    private static final int REQUEST_PICK_FILE = 100;
    private static final int REQUEST_CAMERA = 101;

    private EditText etDocumentName, etNotes;
    private Spinner spinnerCategory;
    private TextView tvFormTitle, tvIssueDate, tvExpiryDate, tvSelectedFile;
    private String issueDate = "";
    private String expiryDate = "";
    private String fileUri = "";
    private String fileName = "";
    private String fileType = "";
    private int editingDocumentId = -1;
    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_document);

        tvFormTitle = findViewById(R.id.tvFormTitle);
        etDocumentName = findViewById(R.id.etDocumentName);
        etNotes = findViewById(R.id.etNotes);
        spinnerCategory = findViewById(R.id.spinnerCategory);
        tvIssueDate = findViewById(R.id.tvIssueDate);
        tvExpiryDate = findViewById(R.id.tvExpiryDate);
        tvSelectedFile = findViewById(R.id.tvSelectedFile);

        Button btnSave = findViewById(R.id.btnSaveDocument);
        Button btnCancel = findViewById(R.id.btnCancel);
        Button btnChooseFile = findViewById(R.id.btnChooseFile);
        Button btnTakePhoto = findViewById(R.id.btnTakePhoto);

        String[] categories = {
                "Select category",
                "Personal",
                "Education",
                "Vehicle",
                "Business",
                "Financial",
                "Other"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                categories
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(adapter);

        tvIssueDate.setOnClickListener(v -> showDatePicker(true));
        tvExpiryDate.setOnClickListener(v -> showDatePicker(false));
        btnChooseFile.setOnClickListener(v -> chooseFile());
        btnTakePhoto.setOnClickListener(v -> startActivityForResult(new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE), REQUEST_CAMERA));
        btnSave.setOnClickListener(v -> saveDocument());
        btnCancel.setOnClickListener(v -> finish());

        int documentId = getIntent().getIntExtra("document_id", -1);
        if (documentId != -1) {
            editingDocumentId = documentId;
            tvFormTitle.setText("Edit Document");
            btnSave.setText("Update Document");
            loadDocumentForEditing(documentId, adapter);
        }
    }

    private void loadDocumentForEditing(int documentId, ArrayAdapter<String> adapter) {
        databaseExecutor.execute(() -> {
            Document document = DocumentDatabase.getInstance(getApplicationContext())
                    .documentDao()
                    .getById(documentId);

            runOnUiThread(() -> {
                if (document == null) {
                    Toast.makeText(this, "Document not found", Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }

                etDocumentName.setText(document.name);
                etNotes.setText(document.notes);

                int categoryPosition = adapter.getPosition(document.category);
                if (categoryPosition >= 0) {
                    spinnerCategory.setSelection(categoryPosition);
                }

                issueDate = document.issueDate == null ? "" : document.issueDate;
                expiryDate = document.expiryDate == null ? "" : document.expiryDate;
                tvIssueDate.setText(issueDate.isEmpty() ? "Select issue date" : issueDate);
                tvExpiryDate.setText(expiryDate.isEmpty() ? "Select expiry date" : expiryDate);

                fileUri = document.fileUri == null ? "" : document.fileUri;
                fileName = document.fileName == null ? "" : document.fileName;
                fileType = document.fileType == null ? "" : document.fileType;
                if (fileUri.isEmpty()) {
                    tvSelectedFile.setText("No file selected");
                } else {
                    tvSelectedFile.setText(getFileNameFromUri(Uri.parse(fileUri)));
                }
            });
        });
    }

    private void chooseFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/jpeg", "image/png", "application/pdf"});
        startActivityForResult(intent, REQUEST_PICK_FILE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_PICK_FILE
                && resultCode == RESULT_OK
                && data != null
                && data.getData() != null) {
            Uri uri = data.getData();
            int takeFlags = data.getFlags()
                    & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);

            if (takeFlags != 0) {
                try {
                    getContentResolver().takePersistableUriPermission(uri, takeFlags);
                } catch (SecurityException ignored) {
                }
            }

            copyPickedFile(uri);
        } else if (requestCode == REQUEST_CAMERA && resultCode == RESULT_OK && data != null && data.getExtras() != null) {
            Bitmap bitmap = (Bitmap) data.getExtras().get("data");
            if (bitmap != null) saveCapturedPhoto(bitmap);
        }
    }

    private void copyPickedFile(Uri uri) {
        String name = getFileNameFromUri(uri);
        String type = getContentResolver().getType(uri);
        if (type == null || !(type.equals("application/pdf") || type.startsWith("image/"))) { Toast.makeText(this, "Unsupported file type", Toast.LENGTH_SHORT).show(); return; }
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            File out = new File(getFilesDir(), System.currentTimeMillis() + "_" + name.replaceAll("[^A-Za-z0-9._-]", "_"));
            try (FileOutputStream fos = new FileOutputStream(out)) { byte[] b = new byte[8192]; int n; while ((n = in.read(b)) > 0) fos.write(b, 0, n); }
            fileUri = Uri.fromFile(out).toString(); fileName = name; fileType = type; tvSelectedFile.setText(name + "\n" + type);
        } catch (Exception e) { Toast.makeText(this, "Could not read file", Toast.LENGTH_SHORT).show(); }
    }
    private void saveCapturedPhoto(Bitmap bitmap) {
        try { File out = new File(getFilesDir(), "photo_" + System.currentTimeMillis() + ".jpg"); try (FileOutputStream fos = new FileOutputStream(out)) { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos); } fileUri = Uri.fromFile(out).toString(); fileName = out.getName(); fileType = "image/jpeg"; tvSelectedFile.setText(fileName + "\nCamera photo"); } catch (Exception e) { Toast.makeText(this, "Could not save photo", Toast.LENGTH_SHORT).show(); }
    }

    private String getFileNameFromUri(Uri uri) {
        Cursor cursor = getContentResolver().query(
                uri,
                new String[]{OpenableColumns.DISPLAY_NAME},
                null,
                null,
                null
        );

        if (cursor != null) {
            try {
                int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (cursor.moveToFirst() && nameIndex >= 0) {
                    return cursor.getString(nameIndex);
                }
            } finally {
                cursor.close();
            }
        }

        String path = uri.getPath();
        if (path == null || path.isEmpty()) {
            return "Selected file";
        }
        return path.substring(path.lastIndexOf('/') + 1);
    }

    private void showDatePicker(boolean isIssueDate) {
        Calendar calendar = Calendar.getInstance();

        DatePickerDialog picker = new DatePickerDialog(
                this,
                (view, year, month, day) -> {
                    String selectedDate = String.format(
                            Locale.US,
                            "%04d-%02d-%02d",
                            year,
                            month + 1,
                            day
                    );

                    if (isIssueDate) {
                        issueDate = selectedDate;
                        tvIssueDate.setText(selectedDate);
                    } else {
                        expiryDate = selectedDate;
                        tvExpiryDate.setText(selectedDate);
                    }
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        picker.show();
    }

    private void saveDocument() {
        String name = etDocumentName.getText().toString().trim();
        String notes = etNotes.getText().toString().trim();

        if (name.isEmpty()) {
            etDocumentName.setError("Please enter a document name");
            etDocumentName.requestFocus();
            return;
        }

        if (spinnerCategory.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Please choose a category", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!issueDate.isEmpty() && !expiryDate.isEmpty()
                && expiryDate.compareTo(issueDate) < 0) {
            Toast.makeText(
                    this,
                    "Expiry date cannot be before issue date",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        String category = spinnerCategory.getSelectedItem().toString();
        Document document = new Document(
                name,
                category,
                issueDate,
                expiryDate,
                notes,
                fileUri
        );
        document.fileName = fileName;
        document.fileType = fileType;
        boolean isEditing = editingDocumentId != -1;
        if (isEditing) {
            document.id = editingDocumentId;
        }

        databaseExecutor.execute(() -> {
            DocumentDao dao = DocumentDatabase.getInstance(getApplicationContext())
                    .documentDao();

            if (isEditing) {
                dao.update(document);
            } else {
                dao.insert(document);
            }

            runOnUiThread(() -> {
                String message = isEditing ? "Document updated" : "Document saved";
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }

    @Override
    protected void onDestroy() {
        databaseExecutor.shutdown();
        super.onDestroy();
    }
}
