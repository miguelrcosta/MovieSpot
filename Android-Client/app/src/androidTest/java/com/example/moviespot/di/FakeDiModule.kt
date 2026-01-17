package com.example.moviespot.di

import com.example.moviespot.data.remote.api.*
import com.example.moviespot.data.repository.*
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit

object FakeDiModule {

    lateinit var movieApi: MovieApiService
    lateinit var cinemaApi: CinemaApiService
    lateinit var cinemaHallApi: CinemaHallApiService
    lateinit var sessionApi: SessionApiService
    lateinit var seatApi: SeatApiService
    lateinit var bookingApi: BookingApiService
    lateinit var voucherApi: VoucherApiService
    lateinit var movieRepository: MovieRepository
    lateinit var cinemaRepository: CinemaRepository
    lateinit var cinemaHallRepository: CinemaHallRepository
    lateinit var sessionRepository: SessionRepository
    lateinit var seatRepository: SeatRepository
    lateinit var bookingRepository: BookingRepository
    lateinit var voucherRepository: VoucherRepository

    @OptIn(ExperimentalSerializationApi::class)
    fun init(baseUrl: String) {

        val json = Json {
            isLenient = true
            ignoreUnknownKeys = true
            explicitNulls = false
            coerceInputValues = true
        }

        val retrofit = Retrofit.Builder()
            .baseUrl(baseUrl)
            .addConverterFactory(
                json.asConverterFactory("application/json".toMediaType())
            )
            .build()

        movieApi      = retrofit.create(MovieApiService::class.java)
        cinemaApi     = retrofit.create(CinemaApiService::class.java)
        cinemaHallApi = retrofit.create(CinemaHallApiService::class.java)
        sessionApi    = retrofit.create(SessionApiService::class.java)
        seatApi       = retrofit.create(SeatApiService::class.java)
        bookingApi    = retrofit.create(BookingApiService::class.java)
        voucherApi    = retrofit.create(VoucherApiService::class.java)

        movieRepository      = MovieRepository(movieApi)
        cinemaRepository     = CinemaRepository(cinemaApi)
        cinemaHallRepository = CinemaHallRepository(cinemaHallApi)
        sessionRepository    = SessionRepository(sessionApi)
        seatRepository       = SeatRepository(seatApi)
        bookingRepository    = BookingRepository(bookingApi)
        voucherRepository    = VoucherRepository(voucherApi)
    }
}
