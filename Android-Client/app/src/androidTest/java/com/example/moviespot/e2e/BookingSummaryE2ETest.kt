package com.example.moviespot.e2e

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.moviespot.data.dto.BookingCreateDto
import com.example.moviespot.di.FakeDiModule
import com.example.moviespot.presentation.screens.booking.BookingSummaryScreen
import com.example.moviespot.presentation.screens.booking.BookingViewModel
import com.example.moviespot.presentation.screens.booking.VoucherViewModel
import kotlinx.serialization.json.Json
import okhttp3.mockwebserver.*
import org.junit.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BookingSummaryE2ETest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var server: MockWebServer

    private var proceedCalled = false
    private var proceedBookingId: Int? = null
    private var proceedVoucherId: Int? = null
    private var proceedUserId: Int? = null

    @Before
    fun setup() {
        server = MockWebServer()
        server.dispatcher = dispatcher
        server.start()
        FakeDiModule.init(server.url("/").toString())
    }

    @After
    fun teardown() {
        server.shutdown()
    }

    private val sessionJson = """
{
  "id":99,
  "movieId":1,
  "movieTitle":"Duna",
  "cinemaHallId":10,
  "cinemaHallName":"NOS Colombo",
  "createdBy":1,
  "createdByName":"Admin",
  "startDate":"2099-12-31T21:30:00",
  "endDate":"2099-12-31T23:30:00",
  "price":10.0,
  "createdAt":"2025-01-01T12:00:00",
  "updatedAt":"2025-01-01T12:00:00"
}
"""

    private val seat1Json = """
{
  "id":1,
  "cinemaHallId":10,
  "seatNumber":"A1",
  "seatType":"Normal",
  "price":10.00,
  "createdAt":"2025-01-01T12:00:00",
  "updatedAt":"2025-01-01T12:00:00"
}
"""

    private val seat2Json = """
{
  "id":2,
  "cinemaHallId":10,
  "seatNumber":"A2",
  "seatType":"Normal",
  "price":10.00,
  "createdAt":"2025-01-01T12:00:00",
  "updatedAt":"2025-01-01T12:00:00"
}
"""

    private val voucherJson = """
{
  "id":5,
  "code":"PROMO10",
  "value":0.1,
  "validUntil":"2099-12-31",
  "maxUsages":10,
  "usages":2,
  "createdAt":"2025-01-01T12:00:00",
  "updatedAt":"2025-01-01T12:00:00"
}
"""

    private val createBookingJson = """
{
  "id":777,
  "userId":1,
  "sessionId":99,
  "bookingDate":"2025-01-01T12:00:00",
  "status":true,
  "totalAmount":18.00,
  "createdAt":"2025-01-01T12:00:00",
  "updatedAt":"2025-01-01T12:00:00"
}
"""

    private var bookingErrorCode: Int? = null
    private var voucherErrorCode: Int? = null
    private var simulateVoucherNetworkError = false

    private val dispatcher = object : Dispatcher() {

        override fun dispatch(request: RecordedRequest): MockResponse {

            val path = request.path ?: ""

            return when {

                path == "/Session/99" && request.method == "GET" ->
                    MockResponse()
                        .setResponseCode(200)
                        .setBody(sessionJson)

                path.startsWith("/seat/") &&
                        path.contains("/price/") &&
                        request.method == "GET" -> when {

                    path.contains("/1/price/") -> MockResponse().setBody(seat1Json)
                    path.contains("/2/price/") -> MockResponse().setBody(seat2Json)
                    else -> MockResponse().setResponseCode(404)
                }

                path == "/session/99/available-seats" && request.method == "GET" ->
                    MockResponse()
                        .setResponseCode(200)
                        .setBody("[]")

                path.startsWith("/seat/") &&
                        !path.contains("/price/") &&
                        request.method == "GET" ->
                    MockResponse()
                        .setResponseCode(200)
                        .setBody(seat1Json)

                path.startsWith("/seat/hall/") && request.method == "GET" ->
                    MockResponse()
                        .setResponseCode(200)
                        .setBody("[]")

                path.startsWith("/Voucher/validate/") && request.method == "GET" ->
                    when {
                        simulateVoucherNetworkError ->
                            MockResponse()
                                .setSocketPolicy(SocketPolicy.DISCONNECT_AT_START)

                        voucherErrorCode != null ->
                            MockResponse()
                                .setResponseCode(voucherErrorCode!!)
                                .setBody("{}")

                        else ->
                            MockResponse()
                                .setResponseCode(200)
                                .setBody(voucherJson)
                    }

                path == "/Booking" && request.method == "POST" ->
                    if (bookingErrorCode != null) {

                        MockResponse()
                            .setResponseCode(bookingErrorCode!!)
                            .setBody("")

                    } else {

                        val body = request.body.readUtf8()

                        val received =
                            Json.decodeFromString<BookingCreateDto>(body)

                        Assert.assertEquals(
                            BookingCreateDto(
                                userId = 1,
                                sessionId = 99,
                                seatIds = listOf(1, 2)
                            ),
                            received
                        )

                        MockResponse()
                            .setResponseCode(200)
                            .setBody(createBookingJson)
                    }

                path.startsWith("/Booking/user/") && request.method == "GET" ->
                    MockResponse()
                        .setResponseCode(200)
                        .setBody("[]")

                path.startsWith("/Booking/") && request.method == "GET" ->
                    MockResponse()
                        .setResponseCode(200)
                        .setBody(createBookingJson)

                else -> {
                    println("UNMOCKED CALL → ${request.method} $path")
                    MockResponse()
                        .setResponseCode(200)
                        .setBody("{}")
                }
            }
        }
    }

    private fun launchScreen() {

        val bookingViewModel = BookingViewModel(
            FakeDiModule.bookingRepository,
            FakeDiModule.sessionRepository,
            FakeDiModule.seatRepository
        )

        val voucherViewModel = VoucherViewModel(
            FakeDiModule.voucherRepository
        )

        composeRule.setContent {

            BookingSummaryScreen(
                bookingViewModel = bookingViewModel,
                voucherViewModel = voucherViewModel,
                sessionId = 99,
                seatIds = listOf(1, 2),

                onProceedPayment = { bId, vId, uId ->
                    proceedCalled = true
                    proceedBookingId = bId
                    proceedVoucherId = vId
                    proceedUserId = uId
                },

                onBack = {}
            )
        }

        composeRule.runOnIdle {
            bookingViewModel.loadSessionForSummary(99)
            bookingViewModel.setSeatsForSummary(
                seatIds = listOf(1, 2),
                sessionId = 99
            )
        }

        composeRule.waitUntil {
            composeRule.onAllNodesWithText("20,00€").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun resetFlags() {
        proceedCalled = false
        proceedBookingId = null
        proceedVoucherId = null
        proceedUserId = null
        bookingErrorCode = null
        voucherErrorCode = null
        simulateVoucherNetworkError = false
    }

    @Test
    fun success_withVoucher() {
        resetFlags()
        launchScreen()

        composeRule.onNodeWithTag("VoucherCodeInput")
            .performTextInput("PROMO10")
        composeRule.onNodeWithText("Apply Voucher").performClick()

        composeRule.waitUntil {
            composeRule.onAllNodesWithText("18,00€")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeRule.onNodeWithText("Proceed to Payment").performClick()

        composeRule.waitUntil { proceedCalled }

        Assert.assertTrue(proceedCalled)
        Assert.assertEquals(777, proceedBookingId)
        Assert.assertEquals(5, proceedVoucherId)
        Assert.assertEquals(1, proceedUserId)
    }

    @Test
    fun success_withoutVoucher() {
        resetFlags()
        launchScreen()

        composeRule.onNodeWithText("Proceed to Payment").performClick()

        composeRule.waitUntil { proceedCalled }

        Assert.assertTrue(proceedCalled)
        Assert.assertEquals(777, proceedBookingId)
        Assert.assertNull(proceedVoucherId)
        Assert.assertEquals(1, proceedUserId)
    }

    @Test
    fun voucher_not_found_404() {
        resetFlags()
        voucherErrorCode = 404
        launchScreen()

        composeRule.onNodeWithTag("VoucherCodeInput").performTextInput("NOEXIST")
        composeRule.onNodeWithText("Apply Voucher").performClick()

        composeRule.waitUntil {
            composeRule.onAllNodesWithText("Voucher não encontrado.")
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun voucher_invalid_400() {
        resetFlags()
        voucherErrorCode = 400
        launchScreen()

        composeRule.onNodeWithTag("VoucherCodeInput")
            .performTextInput("EXPIRED")

        composeRule.onNodeWithText("Apply Voucher")
            .performClick()

        composeRule.waitUntilAtLeastOneExists(
            hasText("Voucher inválido, expirado ou sem usos."),
            timeoutMillis = 10_000
        )
    }

    @Test
    fun voucher_network_error() {
        resetFlags()
        simulateVoucherNetworkError = true
        launchScreen()

        composeRule.onNodeWithTag("VoucherCodeInput").performTextInput("PROMO10")
        composeRule.onNodeWithText("Apply Voucher").performClick()

        composeRule.waitUntil {
            composeRule.onAllNodesWithText("Sem ligação à internet.")
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun booking_400_invalid_seats() {
        resetFlags()
        bookingErrorCode = 400
        launchScreen()

        composeRule.onNodeWithText("Proceed to Payment").performClick()

        composeRule.waitUntil {
            composeRule.onAllNodesWithText("Lugares inválidos ou já ocupados.")
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun booking_generic_error() {
        resetFlags()
        bookingErrorCode = 500
        launchScreen()

        composeRule.onNodeWithText("Proceed to Payment").performClick()

        composeRule.waitUntil {
            composeRule.onAllNodes(
                hasText("Erro no servidor", substring = true)
            ).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
