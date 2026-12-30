package com.steven.smartrehab.remote

data class RegisterRequest(
    val email: String,
    val password: String,
    val displayName: String,
    val role: String
)

data class LoginRequest(val email: String, val password: String)

data class RefreshRequest(val refreshToken: String)

data class UserDto(
    val id: String,
    val email: String,
    val displayName: String,
    val role: String
)

data class AuthResponse(
    val user: UserDto,
    val accessToken: String,
    val refreshToken: String
)

data class ExerciseDto(val id: String, val name: String)

data class InvitationDto(val code: String, val expiresAt: String)

data class LinkRequest(val code: String)

data class LinkResponse(val therapistId: String, val displayName: String)

data class TherapistDto(
    val therapistId: String,
    val displayName: String,
    val linkedAt: String
)

data class PatientSummaryDto(
    val patientId: String,
    val displayName: String,
    val linkedAt: String,
    val sessionCount: Int,
    val lastSessionAt: String?,
    val score: Int?
)

data class SessionRequest(
    val exerciseId: String,
    val side: String,
    val startedAt: String,
    val durationSeconds: Int,
    val totalReps: Int,
    val correctReps: Int,
    val incorrectReps: Int,
    val averageAngle: Double?
)

data class SessionDto(
    val id: String,
    val exerciseId: String,
    val side: String,
    val startedAt: String,
    val durationSeconds: Int,
    val totalReps: Int,
    val correctReps: Int,
    val incorrectReps: Int,
    val averageAngle: Double?
)

data class ProgressPointDto(
    val date: String,
    val sessionCount: Int,
    val totalReps: Int,
    val correctReps: Int,
    val correctRate: Double?,
    val averageAngle: Double?
)

data class ProgressSummaryDto(
    val sessionCount: Int,
    val totalReps: Int,
    val correctReps: Int,
    val correctRate: Double?,
    val averageAngle: Double?
)

data class ProgressDto(
    val from: String,
    val to: String,
    val summary: ProgressSummaryDto,
    val points: List<ProgressPointDto>
)