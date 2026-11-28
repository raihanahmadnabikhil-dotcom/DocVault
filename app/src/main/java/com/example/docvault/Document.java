package com.example.docvault;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "documents")
public class Document {

    @PrimaryKey(autoGenerate = true)
    public int id;

    public String name;
    public String category;
    public String issueDate;
    public String expiryDate;
    public String notes;
    public String fileUri;
    public String fileName;
    public String fileType;
    public boolean isTrashed;

    public Document() {
    }

    public Document(String name, String category, String issueDate, String expiryDate, String notes, String fileUri) {
        this.name = name;
        this.category = category;
        this.issueDate = issueDate;
        this.expiryDate = expiryDate;
        this.notes = notes;
        this.fileUri = fileUri;
        this.fileName = "";
        this.fileType = "";
        this.isTrashed = false;
    }
}
