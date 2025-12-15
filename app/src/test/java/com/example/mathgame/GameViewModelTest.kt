package com.example.mathgame

import android.app.Application
import android.content.SharedPreferences
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.any
import org.mockito.kotlin.whenever

class GameViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @Mock
    lateinit var application: Application
    
    @Mock
    lateinit var sharedPreferences: SharedPreferences
    
    @Mock
    lateinit var editor: SharedPreferences.Editor

    private lateinit var viewModel: GameViewModel

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        
        whenever(application.applicationContext).thenReturn(application)
        whenever(application.getSharedPreferences(any(), any())).thenReturn(sharedPreferences)
        whenever(sharedPreferences.edit()).thenReturn(editor)
        whenever(editor.putInt(any(), any())).thenReturn(editor)
        whenever(sharedPreferences.getInt(any(), any())).thenReturn(0)

        viewModel = GameViewModel(application)
    }

    @Test
    fun `generateNewLevel creates target in correct range for EASY`() {
        viewModel.startNewGame(Difficulty.EASY)
        val target = viewModel.uiState.value.targetNumber
        assertTrue("Target $target should be >= 1", target >= 1)
        assertTrue("Target $target should be <= 21", target <= 21)
    }

    @Test
    fun `checkEquation updates score on correct matching`() {
        viewModel.startNewGame(Difficulty.EASY)
        val target = viewModel.uiState.value.targetNumber
        
        // Strategy: num1 = target, op = "+", num2 = "0" -> target + 0 = target
        viewModel.onDigitDropped(target.toString(), true)
        viewModel.onOperatorDropped("+")
        viewModel.onDigitDropped("0", false)
        
        assertEquals(true, viewModel.uiState.value.isCorrect)
        assertEquals(1, viewModel.uiState.value.correctCount)
    }
    
    @Test
    fun `checkEquation fails on wrong matching`() {
        viewModel.startNewGame(Difficulty.EASY)
        val target = viewModel.uiState.value.targetNumber
         
        // Strategy: num1 = target + 1, op = "+", num2 = "0" -> target+1 != target
        viewModel.onDigitDropped((target + 1).toString(), true)
        viewModel.onOperatorDropped("+")
        viewModel.onDigitDropped("0", false)
        
        // isCorrect should be null (still active/wrong but not confirmed? logic says nothing happens if wrong, unless timeout)
        // Wait, checkEquation logic: 
        // if (matches) { isCorrect = true ... }
        // else { ... nothing maps "matches=false" to "isCorrect=false" immediately? }
        
        // Looking at GameViewModel output earlier:
        // if (matches) { ... }
        // It does NOT set isCorrect=false if wrong. It allows retrying. Only timeout sets isCorrect=false.
        
        assertEquals(null, viewModel.uiState.value.isCorrect)
    }
}
