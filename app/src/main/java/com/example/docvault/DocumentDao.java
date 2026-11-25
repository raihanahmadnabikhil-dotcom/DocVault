package com.example.docvault;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface DocumentDao {

    @Insert
    void insert(Document document);

    @Update
    void update(Document document);

    @Delete
    void delete(Document document);

    @Query("SELECT * FROM documents WHERE id = :id")
    Document getById(int id);

    @Query("SELECT * FROM documents ORDER BY id DESC")
    List<Document> getAll();
}
