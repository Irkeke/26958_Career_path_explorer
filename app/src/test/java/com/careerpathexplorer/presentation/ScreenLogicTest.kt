package com.careerpathexplorer.presentation

import androidx.lifecycle.SavedStateHandle
import com.careerpathexplorer.navigation.Routes
import com.careerpathexplorer.presentation.authentication.LoginViewModel
import com.careerpathexplorer.presentation.authentication.RegisterViewModel
import com.careerpathexplorer.presentation.careers.CareerListsViewModel
import com.careerpathexplorer.presentation.comparison.CompareViewModel
import com.careerpathexplorer.presentation.comparison.Slot
import com.careerpathexplorer.testing.FakeAuthRepository
import com.careerpathexplorer.testing.FakeCareerRepository
import com.careerpathexplorer.testing.FakeFavouritesRepository
import com.careerpathexplorer.testing.FakeResultsRepository
import com.careerpathexplorer.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ScreenLogicTest {

    @get:Rule val mainRule = MainDispatcherRule()

    // ------------------------------------------------------------ input validation

    @Test
    fun loginRejectsInvalidInputWithoutCallingFirebase() = runTest {
        val auth = FakeAuthRepository(user = null)
        val vm = LoginViewModel(auth)
        vm.onEmail("not-an-email")
        vm.submit()
        assertNotNull(vm.state.value.emailError)
        assertNotNull(vm.state.value.passwordError)
        assertEquals(0, auth.signInCalls)
    }

    @Test
    fun loginSucceedsWithValidInput() = runTest {
        val auth = FakeAuthRepository(user = null)
        val vm = LoginViewModel(auth)
        vm.onEmail("alice@example.com")
        vm.onPassword("career2026")
        vm.submit()
        advanceUntilIdle()
        assertEquals(1, auth.signInCalls)
        assertTrue(vm.state.value.signedIn)
        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun loginShowsTheFailureMessage() = runTest {
        val auth = FakeAuthRepository(user = null).apply { signInResult = Result.failure(IllegalStateException("Wrong password")) }
        val vm = LoginViewModel(auth)
        vm.onEmail("alice@example.com")
        vm.onPassword("career2026")
        vm.submit()
        advanceUntilIdle()
        assertFalse(vm.state.value.signedIn)
        assertEquals("Wrong password", vm.state.value.errorMessage)
    }

    @Test
    fun registerChecksEveryField() = runTest {
        val vm = RegisterViewModel(FakeAuthRepository(user = null))
        vm.onName("A")
        vm.onEmail("alice@")
        vm.onPassword("short")
        vm.onConfirm("different")
        vm.submit()
        val s = vm.state.value
        assertNotNull(s.nameError)
        assertNotNull(s.emailError)
        assertNotNull(s.passwordError)
        assertNotNull(s.confirmError)
        assertFalse(s.registered)
    }

    // ------------------------------------------------------------ favourite management

    @Test
    fun favouriteToggleAddsThenRemoves() = runTest {
        val favourites = FakeFavouritesRepository()
        val vm = CareerListsViewModel(FakeCareerRepository(), FakeResultsRepository(), favourites)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        advanceUntilIdle()

        vm.toggleFavourite("nurse")
        advanceUntilIdle()
        assertEquals(setOf("nurse"), vm.state.value.favouriteIds)
        assertEquals(listOf("nurse"), vm.state.value.favouriteCareers.map { it.id })

        vm.toggleFavourite("nurse")
        advanceUntilIdle()
        assertTrue(vm.state.value.favouriteIds.isEmpty())
        assertEquals(1, favourites.addCalls)
        assertEquals(1, favourites.removeCalls)
    }

    @Test
    fun favouritesNeverContainDuplicates() = runTest {
        val favourites = FakeFavouritesRepository()
        favourites.add("dev")
        favourites.add("dev")
        assertEquals(setOf("dev"), favourites.ids.value)
    }

    @Test
    fun favouriteFailureIsShownToTheStudent() = runTest {
        val favourites = FakeFavouritesRepository().apply { failWith = IllegalStateException("Please sign in first.") }
        val vm = CareerListsViewModel(FakeCareerRepository(), FakeResultsRepository(), favourites)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        advanceUntilIdle()
        vm.toggleFavourite("dev")
        advanceUntilIdle()
        assertEquals("Please sign in first.", vm.state.value.message)
        vm.messageShown()
        advanceUntilIdle()
        assertNull(vm.state.value.message)
    }

    @Test
    fun searchAndCategoryFilterTheCareerList() = runTest {
        val vm = CareerListsViewModel(FakeCareerRepository(), FakeResultsRepository(), FakeFavouritesRepository())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        advanceUntilIdle()
        vm.onQuery("nur")
        advanceUntilIdle()
        assertEquals(listOf("nurse"), vm.state.value.filteredCareers.map { it.id })
        vm.onQuery("")
        vm.onCategory("Technology")
        advanceUntilIdle()
        assertEquals(listOf("dev"), vm.state.value.filteredCareers.map { it.id })
        vm.onCategory("Technology") // tapping the selected chip again clears the filter
        advanceUntilIdle()
        assertEquals(2, vm.state.value.filteredCareers.size)
    }

    // ------------------------------------------------------------ comparison logic

    private fun compareViewModel(a: String? = null, b: String? = null) = CompareViewModel(
        SavedStateHandle(listOfNotNull(a?.let { Routes.ARG_CAREER_A to it }, b?.let { Routes.ARG_CAREER_B to it }).toMap()),
        FakeCareerRepository(),
        FakeResultsRepository(),
    )

    @Test
    fun compareStartsWithTheCareerItWasOpenedFrom() = runTest {
        val vm = compareViewModel(a = "dev")
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        advanceUntilIdle()
        assertEquals("dev", vm.state.value.careerA?.id)
        assertNull(vm.state.value.careerB)
        assertFalse(vm.state.value.canCompare)
    }

    @Test
    fun cannotCompareACareerWithItself() = runTest {
        val vm = compareViewModel(a = "dev")
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        advanceUntilIdle()
        vm.openPicker(Slot.B)
        vm.pick("dev")
        advanceUntilIdle()
        assertEquals("Choose two different careers", vm.state.value.selectionError)
        assertNull(vm.state.value.careerBId)
        assertEquals(Slot.B, vm.state.value.pickingSlot) // picker stays open
    }

    @Test
    fun pickingTwoDifferentCareersAllowsComparisonAndSwap() = runTest {
        val vm = compareViewModel(a = "dev")
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        advanceUntilIdle()
        vm.openPicker(Slot.B)
        vm.pick("nurse")
        advanceUntilIdle()
        assertTrue(vm.state.value.canCompare)
        assertNull(vm.state.value.pickingSlot)
        vm.swap()
        advanceUntilIdle()
        assertEquals("nurse", vm.state.value.careerAId)
        assertEquals("dev", vm.state.value.careerBId)
    }
}
