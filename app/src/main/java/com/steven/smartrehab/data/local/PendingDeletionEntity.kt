package com.steven.smartrehab.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

// Suppression a transmettre au serveur : la seance est deja supprimee du telephone.
@Entity(tableName = "pending_deletions")
data class PendingDeletionEntity(
    @PrimaryKey
    val remoteId: String,
    val ownerId: String
)
