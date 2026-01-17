package com.example.moviespot.data.repository

import com.example.moviespot.data.dto.MovieDto
import com.example.moviespot.data.remote.api.MovieApiService

class MovieRepository(
    private val api: MovieApiService
) {

    suspend fun getAllMovies(): List<MovieDto>? {
        val response = api.getAllMovies()
        return if (response.isSuccessful) response.body() else null
    }

    suspend fun getMovieById(id: Int): MovieDto? {
        val response = api.getMovieById(id)
        return if (response.isSuccessful) response.body() else null
    }
}
