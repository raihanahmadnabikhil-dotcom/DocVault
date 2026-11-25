package com.example.docvault;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

@Database(entities = {Document.class}, version = 2, exportSchema = false)
public abstract class DocumentDatabase extends RoomDatabase {

    private static volatile DocumentDatabase INSTANCE;

    private static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE documents ADD COLUMN fileUri TEXT");
        }
    };

    public abstract DocumentDao documentDao();

    public static DocumentDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (DocumentDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    DocumentDatabase.class,
                                    "docvault_database"
                            )
                            .addMigrations(MIGRATION_1_2)
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
