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

    @Query("SELECT * FROM documents WHERE isTrashed = 0 ORDER BY id DESC")
    List<Document> getAll();
    @Query("SELECT * FROM documents WHERE isTrashed = 1 ORDER BY id DESC") List<Document> getTrash();
    @Query("SELECT * FROM documents WHERE name LIKE '%' || :query || '%' AND isTrashed = 0 ORDER BY id DESC") List<Document> search(String query);
    @Query("UPDATE documents SET isTrashed = :trashed WHERE id = :id") void setTrashed(int id, boolean trashed);
    @Query("DELETE FROM documents WHERE id = :id") void deleteById(int id);
}
