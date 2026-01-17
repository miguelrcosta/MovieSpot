package com.example.moviespot.presentation.screens.booking

import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.moviespot.data.dto.BookingCreateDto
import com.example.moviespot.data.dto.BookingResponseDto
import com.example.moviespot.data.repository.BookingRepository
import com.example.moviespot.data.repository.SeatRepository
import com.example.moviespot.data.repository.SessionRepository
import com.example.moviespot.data.remote.auth.TokenProvider
import com.example.moviespot.data.repository.ReviewRepository
import com.example.moviespot.utils.TopicManager
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import java.time.LocalDateTime
import java.time.OffsetDateTime

class BookingViewModel(
    private val bookingRepo: BookingRepository,
    private val sessionRepo: SessionRepository,
    private val seatRepo: SeatRepository,
    private val reviewRepo: ReviewRepository
) : ViewModel() {

    data class BookingSummaryState(
        val movieTitle: String = "",
        val cinemaName: String = "",
        val sessionDate: String = "",
        val sessionTime: String = "",
        val selectedSeats: List<String> = emptyList(),
        val seatsWithPrice: List<Pair<String, Double>> = emptyList(),
        val totalPrice: Double = 0.0,
        val error: String? = null,
        val isLoading: Boolean = false
    )

    var summaryState by mutableStateOf(BookingSummaryState())
        private set

    fun loadSessionForSummary(sessionId: Int) {
        viewModelScope.launch {
            try {
                summaryState = summaryState.copy(isLoading = true, error = null)

                val session = sessionRepo.getSessionById(sessionId)
                    ?: throw IllegalStateException("Sessão não encontrada.")

                summaryState = summaryState.copy(
                    isLoading = false,
                    movieTitle = session.movieTitle ?: "",
                    cinemaName = session.cinemaHallName ?: "",
                    sessionDate = session.startDate.substringBefore("T"),
                    sessionTime = session.startDate.substringAfter("T").substring(0, 5)
                )

            } catch (e: HttpException) {
                summaryState = summaryState.copy(
                    isLoading = false,
                    error = "Erro a carregar sessão (${e.code()})."
                )
            } catch (e: Exception) {
                summaryState = summaryState.copy(
                    isLoading = false,
                    error = e.message ?: "Erro inesperado ao carregar sessão."
                )
            }
        }
    }

    fun setSeatsForSummary(seatIds: List<Int>, sessionId: Int) {
        viewModelScope.launch {
            try {
                summaryState = summaryState.copy(isLoading = true, error = null)

                val seatPrices = seatIds.map { seatId ->
                    async {
                        val dto = seatRepo.getSeatPrice(seatId, sessionId)
                        dto.seatNumber to dto.price
                    }
                }.awaitAll()

                summaryState = summaryState.copy(
                    isLoading = false,
                    selectedSeats = seatPrices.map { it.first },
                    seatsWithPrice = seatPrices,
                    totalPrice = seatPrices.sumOf { it.second }
                )

            } catch (e: HttpException) {
                summaryState = summaryState.copy(
                    isLoading = false,
                    error = "Erro ao obter preços (${e.code()})."
                )
            } catch (e: Exception) {
                summaryState = summaryState.copy(
                    isLoading = false,
                    error = e.message ?: "Erro inesperado ao carregar preços."
                )
            }
        }
    }

    var selectedBooking by mutableStateOf<BookingResponseDto?>(null)
        private set

    var createSuccess by mutableStateOf(false)
        private set

    var isCreating by mutableStateOf(false)
    var createError by mutableStateOf<String?>(null)

    fun createBooking(
        sessionId: Int,
        seatIds: List<Int>,
        voucherId: Int?,
        tokenProvider: TokenProvider,
        onProceedPayment: (bookingId: Int, voucherId: Int?, userId: Int) -> Unit
    ) {
        val userId = tokenProvider.getUserId() ?: run {
            createError = "Sessão expirada. Faz login novamente."
            return
        }

        viewModelScope.launch {
            isCreating = true
            createError = null
            createSuccess = false

            try {

                val booking = bookingRepo.createBooking(
                    BookingCreateDto(
                        userId = userId,
                        sessionId = sessionId,
                        seatIds = seatIds
                    )
                ) ?: throw IllegalStateException("Erro ao criar reserva.")

                selectedBooking = booking
                createSuccess = true

                TopicManager.subscribeToSession(sessionId)

                onProceedPayment(
                    booking.id,
                    voucherId,
                    userId
                )

            } catch (e: HttpException) {

                createError = when (e.code()) {

                    400 -> "Lugares inválidos ou já ocupados."
                    404 -> "Sessão não encontrada."
                    401 -> "Sessão expirada. Faz login novamente."

                    else -> "Erro no servidor (${e.code()})."
                }

            } catch (_: IOException) {
                createError = "Sem ligação à internet."

            } catch (e: Exception) {
                createError = e.message ?: "Erro inesperado ao criar reserva."

            } finally {
                isCreating = false
            }
        }
    }



    /* ============================= FCM ============================= */

    fun subscribeToUserSessionTopics(tokenProvider: TokenProvider) {
        viewModelScope.launch {
            try {
                val userId = tokenProvider.getUserId() ?: return@launch

                val userBookings = bookingRepo.getBookingsByUser(userId) ?: emptyList()

                userBookings
                    .map { it.sessionId }
                    .distinct()
                    .forEach {
                        TopicManager.subscribeToSession(it)
                    }

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /* ============================================================
                          AUTO REVIEW CHECK
   ============================================================ */

    val pendingReviewBookingId = mutableStateOf<Int?>(null)

    @RequiresApi(Build.VERSION_CODES.O)
    fun loadBookingsForReviewCheck(tokenProvider: TokenProvider) {

        val userId = tokenProvider.getUserId()

        Log.d("REVIEW_CHECK", "➡ UserId = $userId")

        if (userId == null) return

        viewModelScope.launch {

            try {

                // 1. Buscar todas as bookings do utilizador
                val bookings = bookingRepo.getBookingsByUser(userId) ?: emptyList()

                Log.d("REVIEW_CHECK", "➡ Bookings encontradas = ${bookings.size}")

                if (bookings.isEmpty()) return@launch

                // 2. Buscar todas as reviews do utilizador
                val userReviews = try {
                    reviewRepo.getReviewsByUser(userId)
                } catch (e: Exception) {
                    Log.d("REVIEW_CHECK", "⚠ Erro ao obter reviews: ${e.message}")
                    emptyList()
                }

                Log.d("REVIEW_CHECK", "➡ Reviews do utilizador = ${userReviews.size}")

                bookings.forEach { booking ->

                    Log.d(
                        "REVIEW_CHECK",
                        "▶ Verificar booking #${booking.id} | sessionId=${booking.sessionId}"
                    )

                    // 3. Buscar sessão
                    val session = sessionRepo.getSessionById(booking.sessionId)

                    if (session == null) {
                        Log.d("REVIEW_CHECK", "❌ Sessão não encontrada")
                        return@forEach
                    }

                    // 4. Verificar se a sessão já terminou
                    // 4. Verificar se a sessão já terminou - CORREÇÃO DO TIMEZONE
                    val sessionEnd = OffsetDateTime.parse(session.endDate)
                    val now = OffsetDateTime.now()

                    Log.d(
                        "REVIEW_CHECK",
                        "⏱ Sessão termina em $sessionEnd | Agora = $now"
                    )

                    if (!sessionEnd.isBefore(now)) {
                        Log.d("REVIEW_CHECK", "⏭ Sessão AINDA NÃO TERMINOU")
                        return@forEach
                    }

                    Log.d("REVIEW_CHECK", "✅ Sessão TERMINADA")

                    // 5. Verificar se já existe review para a booking
                    val alreadyReviewed =
                        userReviews.any { review ->
                            review.bookingId == booking.id
                        }

                    Log.d(
                        "REVIEW_CHECK",
                        "📝 Já tinha review? $alreadyReviewed"
                    )

                    if (!alreadyReviewed) {

                        Log.d(
                            "REVIEW_CHECK",
                            "🔥 REVIEW PENDENTE DETETADA -> bookingId=${booking.id}"
                        )

                        pendingReviewBookingId.value = booking.id

                        Log.d(
                            "REVIEW_CHECK",
                            "✅ pendingReviewBookingId set para ${pendingReviewBookingId.value}"
                        )

                        return@launch
                    }
                }

                Log.d("REVIEW_CHECK", "ℹ Nenhuma review pendente encontrada.")

            } catch (e: Exception) {

                Log.e("REVIEW_CHECK", "❌ Erro geral:", e)
            }
        }
    }

    fun clearPendingReview() {

        Log.d(
            "REVIEW_CHECK",
            "🧹 Limpar pendingReviewBookingId (era ${pendingReviewBookingId.value})"
        )

        pendingReviewBookingId.value = null
    }
}

