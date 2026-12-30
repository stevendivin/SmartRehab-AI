package com.steven.smartrehab.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val exerciseName: String,
    val date: Long,           // heure de debut de la seance (timestamp en millisecondes)
    val durationSeconds: Int,
    val totalReps: Int,
    val correctReps: Int,
    val incorrectReps: Int,
    val averageAmplitude: Double,
    // Synchronisation avec le serveur (ajoute en version 2 de la base)
    val remoteId: String = UUID.randomUUID().toString(), // identifiant de la seance sur le serveur
    val exerciseId: String = "",                         // knee_flexion, arm_raise, squat, leg_raise
    val side: String = "",                               // left ou right
    val ownerId: String? = null,                         // compte proprietaire (null : faite sans compte)
    val synced: Boolean = false                          // true une fois recue par le serveur
)
