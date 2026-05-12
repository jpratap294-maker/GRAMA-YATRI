package com.gramayatri.viewmodel

import com.gramayatri.data.model.*
import com.gramayatri.repository.AlertRepository
import com.gramayatri.repository.PingRepository
import com.gramayatri.repository.RouteRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ETAViewModelTest {

    private val pingRepository: PingRepository = mockk()
    private val routeRepository: RouteRepository = mockk()
    private val alertRepository: AlertRepository = mockk()
    
    private lateinit var viewModel: ETAViewModel
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        viewModel = ETAViewModel(pingRepository, routeRepository, alertRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `calculateETA should correctly mark Passed, AtStop and Upcoming stops`() = runTest {
        // Arrange
        val routeId = "route1"
        val stops = listOf(
            Stop("s1", "Stop 1", 5),
            Stop("s2", "Stop 2", 10),
            Stop("s3", "Stop 3", 15)
        )
        val latestPing = Ping("p1", routeId, "s2", "user1", PingType.ON_BUS, System.currentTimeMillis())
        
        every { routeRepository.getStops(routeId) } returns flowOf(stops)
        every { pingRepository.observePings(routeId) } returns flowOf(listOf(latestPing))
        every { alertRepository.getActiveAlerts(routeId) } returns flowOf(emptyList())

        // Act
        viewModel.observeRoute(routeId)

        // Assert
        val etaMap = viewModel.etaMap.value
        assertEquals(ETAState.Passed, etaMap["s1"])
        assertEquals(ETAState.AtStop, etaMap["s2"])
        assertTrue(etaMap["s3"] is ETAState.Upcoming)
        assertEquals(15, (etaMap["s3"] as ETAState.Upcoming).minutes)
    }

    @Test
    fun `calculateETA should return NoData if latest ping is older than 2 hours`() = runTest {
        // Arrange
        val routeId = "route1"
        val stops = listOf(Stop("s1", "Stop 1", 5))
        val staleTimestamp = System.currentTimeMillis() - (3 * 60 * 60 * 1000) // 3 hours ago
        val stalePing = Ping("p1", routeId, "s1", "user1", PingType.ON_BUS, staleTimestamp)

        every { routeRepository.getStops(routeId) } returns flowOf(stops)
        every { pingRepository.observePings(routeId) } returns flowOf(listOf(stalePing))
        every { alertRepository.getActiveAlerts(routeId) } returns flowOf(emptyList())

        // Act
        viewModel.observeRoute(routeId)

        // Assert
        val etaMap = viewModel.etaMap.value
        assertEquals(ETAState.NoData, etaMap["s1"])
    }

    @Test
    fun `viewModel should filter alerts older than 4 hours`() = runTest {
        // Arrange
        val routeId = "route1"
        val now = System.currentTimeMillis()
        val activeAlert = Alert("a1", routeId, AlertType.DELAYED, "Active", "user1", now)
        val expiredAlert = Alert("a2", routeId, AlertType.BREAKDOWN, "Expired", "user2", now - (5 * 60 * 60 * 1000))

        every { routeRepository.getStops(routeId) } returns flowOf(emptyList())
        every { pingRepository.observePings(routeId) } returns flowOf(emptyList())
        every { alertRepository.getActiveAlerts(routeId) } returns flowOf(listOf(activeAlert, expiredAlert))

        // Act
        viewModel.observeRoute(routeId)

        // Assert
        val alerts = viewModel.alerts.value
        assertEquals(1, alerts.size)
        assertEquals("a1", alerts[0].alertId)
    }
}
