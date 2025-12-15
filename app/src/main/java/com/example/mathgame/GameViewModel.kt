package com.example.mathgame

import android.app.Application
import android.os.CountDownTimer
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.random.Random

enum class DifficultyRange(val min: Int, val max: Int) {
    NONE(0, 0),
    EASY(0, 100),
    MEDIUM(100, 500),
    HARD(500, 1000)
}

enum class GifState {
    IDLE,
    YES,
    NO
}

data class GameState(
    val difficulty: DifficultyRange = DifficultyRange.NONE,
    val targetNumber: Int = 0,
    val lives: Int = 3,
    val timeLeft: Int = 30,
    val gifState: GifState = GifState.IDLE,
    
    // Slots
    val slot1: String = "",
    val slot2: String = "", // Operator
    val slot3: String = "",
    
    val isGameActive: Boolean = false,
    val showContinue: Boolean = false
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(GameState())
    val uiState: StateFlow<GameState> = _uiState.asStateFlow()

    private var timer: CountDownTimer? = null

    fun selectDifficulty(diff: DifficultyRange) {
        _uiState.update { it.copy(difficulty = diff, isGameActive = true, lives = 3) }
        startNewLevel()
    }

    fun startNewLevel() {
        // Generate Target
        val diff = _uiState.value.difficulty
        if (diff == DifficultyRange.NONE) return

        val target = Random.nextInt(diff.min, diff.max + 1)
        
        _uiState.update { 
            it.copy(
                targetNumber = target,
                slot1 = "",
                slot2 = "",
                slot3 = "",
                timeLeft = 30,
                gifState = GifState.IDLE,
                showContinue = false,
                isGameActive = true
            )
        }
        startTimer()
    }
    
    fun onDigitDropped(digit: String, isSlot1: Boolean) {
        if (!_uiState.value.isGameActive || _uiState.value.showContinue) return
        
        _uiState.update { 
            it.copy(gifState = GifState.IDLE) // Reset GIF
        }

        _uiState.update { 
            if (isSlot1) {
                // Append digit
                val newVal = if (it.slot1.length < 5) it.slot1 + digit else it.slot1
                it.copy(slot1 = newVal)
            } else {
                val newVal = if (it.slot3.length < 5) it.slot3 + digit else it.slot3
                it.copy(slot3 = newVal)
            }
        }
        // Removed checkAnswer()
    }

    fun onOperatorDropped(op: String) {
        if (!_uiState.value.isGameActive || _uiState.value.showContinue) return
        _uiState.update { it.copy(slot2 = op, gifState = GifState.IDLE) }
        // Removed checkAnswer()
    }
    
    fun clearSlot(slotName: String) {
        if (!_uiState.value.isGameActive || _uiState.value.showContinue) return
        _uiState.update { 
            val base = it.copy(gifState = GifState.IDLE)
            when(slotName) {
                "slot1" -> base.copy(slot1 = "")
                "slot2" -> base.copy(slot2 = "")
                "slot3" -> base.copy(slot3 = "")
                else -> base
            }
        }
    }

    fun checkAnswer() {
        val s = _uiState.value
        // Only check if all slots filled
        if (s.slot1.isNotEmpty() && s.slot2.isNotEmpty() && s.slot3.isNotEmpty()) {
            val n1 = s.slot1.toIntOrNull()
            val n2 = s.slot3.toIntOrNull()
            val op = s.slot2
            val target = s.targetNumber

            if (n1 != null && n2 != null) {
                val isCorrect = when (op) {
                    "+" -> (n1 + n2) == target
                    "-" -> (n1 - n2) == target
                    "x", "*" -> (n1 * n2) == target
                    "÷", "/" -> if (n2 != 0) (n1 / n2) == target else false
                    else -> false
                }

                if (isCorrect) {
                     onCorrectAnswer()
                } else {
                     onWrongAnswer()
                }
            }
        }
    }

    private fun onCorrectAnswer() {
        timer?.cancel()
        _uiState.update { 
            it.copy(
                gifState = GifState.YES, 
                showContinue = true,
                // Don't disable interactions immediately? Or yes? 
                // Spec says: "Devam Et butonu görünür"
            ) 
        }
    }

    private fun onWrongAnswer() {
        // Spec: "no.gif oynatılır", "Yanlış uyarısı", "Can hakkı 1 azalır", "Soru değişmez"
        val currentLives = _uiState.value.lives - 1
        _uiState.update { 
            it.copy(
                lives = currentLives,
                gifState = GifState.NO,
                // Clear slots to let user try again? Or keep them? 
                // Spec implies "Try again" -> usually clean slots or let user fix. 
                // "Kare kullanıcı tarafından doldurulamaz" -> Wait, slots are draggable.
                // Let's clear slots so they can try again or just keep them?
                // I'll keep them but maybe reset gif after a delay?
                // Re-enable IDLE gif after some time? Use a coroutine/timer?
                // For now, set NO, check lives.
            )
        }
        
        if (currentLives <= 0) {
             // Game Over? Back to start?
             // For now just stop timer.
             timer?.cancel()
             _uiState.update { it.copy(isGameActive = false) }
        } else {
             // Reset GIF to IDLE after 2 seconds?
             // Not strictly requested but good UX. 
             // "no.gif oynatılır... Devam Et butonu görünür" -> NO, wait, Continue button is for CORRECT.
             // If wrong: just play NO gif.
        }
    }

    private fun startTimer() {
        timer?.cancel()
        timer = object : CountDownTimer(60000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                _uiState.update { it.copy(timeLeft = (millisUntilFinished / 1000).toInt()) }
            }
            override fun onFinish() {
                 _uiState.update { it.copy(timeLeft = 0) }
                 onWrongAnswer() // Time out acts as wrong? Or separately?
            }
        }.start()
    }
}
