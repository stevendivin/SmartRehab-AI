package com.steven.smartrehab.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @POST("auth/refresh")
    suspend fun refresh(@Body body: RefreshRequest): AuthResponse

    @POST("auth/logout")
    suspend fun logout(@Body body: RefreshRequest): Response<Unit>

    @GET("me")
    suspend fun me(): UserDto

    @GET("exercises")
    suspend fun exercises(): List<ExerciseDto>

    @POST("therapist/invitations")
    suspend fun createInvitation(): InvitationDto

    @POST("patient/links")
    suspend fun link(@Body body: LinkRequest): LinkResponse

    @GET("patient/therapists")
    suspend fun therapists(): List<TherapistDto>

    @DELETE("patient/therapists/{therapistId}")
    suspend fun unlink(@Path("therapistId") therapistId: String): Response<Unit>

    @GET("therapist/patients")
    suspend fun patients(): List<PatientSummaryDto>

    @PUT("patient/sessions/{id}")
    suspend fun putSession(
        @Path("id") id: String,
        @Body body: SessionRequest
    ): Response<SessionDto>

    @GET("patient/sessions")
    suspend fun sessions(
        @Query("exerciseId") exerciseId: String? = null,
        @Query("limit") limit: Int? = null
    ): List<SessionDto>

    @DELETE("patient/sessions/{id}")
    suspend fun deleteSession(@Path("id") id: String): Response<Unit>

    @GET("patient/progress")
    suspend fun progress(
        @Query("exerciseId") exerciseId: String? = null,
        @Query("side") side: String? = null,
        @Query("from") from: String? = null,
        @Query("to") to: String? = null
    ): ProgressDto

    @GET("therapist/patients/{patientId}/sessions")
    suspend fun patientSessions(
        @Path("patientId") patientId: String,
        @Query("exerciseId") exerciseId: String? = null,
        @Query("limit") limit: Int? = null
    ): List<SessionDto>

    @GET("therapist/patients/{patientId}/progress")
    suspend fun patientProgress(
        @Path("patientId") patientId: String,
        @Query("exerciseId") exerciseId: String? = null,
        @Query("side") side: String? = null,
        @Query("from") from: String? = null,
        @Query("to") to: String? = null
    ): ProgressDto
}