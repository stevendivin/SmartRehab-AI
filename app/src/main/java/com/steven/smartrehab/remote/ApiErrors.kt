package com.steven.smartrehab.remote

import com.google.gson.Gson
import retrofit2.HttpException
import java.io.IOException

data class ApiErrorBody(val status: Int, val code: String, val message: String)

private val gson = Gson()

// Code d'erreur de l'API (par exemple EMAIL_ALREADY_USED), ou null si ce n'est pas une erreur API.
fun Throwable.apiErrorCode(): String? = parseBody()?.code

// Message lisible a afficher a l'utilisateur.
fun Throwable.toUserMessage(): String = when (this) {
    is HttpException -> parseBody()?.message ?: "Erreur du serveur (${code()})."
    is IOException -> "Serveur injoignable. Vérifiez la connexion."
    else -> "Erreur inattendue."
}

private fun Throwable.parseBody(): ApiErrorBody? {
    if (this !is HttpException) return null
    return try {
        val raw = response()?.errorBody()?.string() ?: return null
        gson.fromJson(raw, ApiErrorBody::class.java)
    } catch (e: Exception) {
        null
    }
}