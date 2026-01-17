package com.example.moviespot.data.repository

import com.example.moviespot.data.dto.ForgotPasswordRequestDto
import com.example.moviespot.data.dto.ResetPasswordRequestDto
import com.example.moviespot.data.remote.api.UserApiService

class UserRepository(
    private val api: UserApiService
) {

    suspend fun forgotPassword(email: String): Boolean {

        val request = ForgotPasswordRequestDto(email)
        val response = api.forgotPassword(request)

        return response.isSuccessful
    }

    suspend fun resetPassword(token: String, newPassword: String): Boolean {

        val request = ResetPasswordRequestDto(token, newPassword)
        val response = api.resetPassword(request)

        return response.isSuccessful
    }
}
