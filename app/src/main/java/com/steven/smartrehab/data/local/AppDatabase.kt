package com.steven.smartrehab.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [SessionEntity::class, PendingDeletionEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun sessionDao(): SessionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        // Version 1 vers 2 : colonnes de synchronisation. Aucune seance existante n'est perdue.
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sessions ADD COLUMN remoteId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sessions ADD COLUMN exerciseId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sessions ADD COLUMN side TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sessions ADD COLUMN ownerId TEXT")
                db.execSQL("ALTER TABLE sessions ADD COLUMN synced INTEGER NOT NULL DEFAULT 0")

                // Un UUID (version 4) different pour chaque seance existante
                db.execSQL(
                    "UPDATE sessions SET remoteId = lower(" +
                        "hex(randomblob(4)) || '-' || hex(randomblob(2)) || '-4' || " +
                        "substr(hex(randomblob(2)), 2) || '-' || " +
                        "substr('89ab', abs(random()) % 4 + 1, 1) || " +
                        "substr(hex(randomblob(2)), 2) || '-' || hex(randomblob(6)))"
                )

                // Identifiant d'exercice et cote, deduits du nom affiche (ex. "Squat (gauche)")
                db.execSQL(
                    "UPDATE sessions SET exerciseId = CASE " +
                        "WHEN exerciseName LIKE 'Flexion du genou%' THEN 'knee_flexion' " +
                        "WHEN exerciseName LIKE '%vation du bras%' THEN 'arm_raise' " +
                        "WHEN exerciseName LIKE 'Squat%' THEN 'squat' " +
                        "WHEN exerciseName LIKE '%vation de jambe%' THEN 'leg_raise' " +
                        "ELSE 'knee_flexion' END"
                )
                db.execSQL(
                    "UPDATE sessions SET side = CASE " +
                        "WHEN exerciseName LIKE '%(droite)' THEN 'right' ELSE 'left' END"
                )

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS pending_deletions (" +
                        "remoteId TEXT NOT NULL, ownerId TEXT NOT NULL, PRIMARY KEY(remoteId))"
                )
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "smartrehab_database"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
