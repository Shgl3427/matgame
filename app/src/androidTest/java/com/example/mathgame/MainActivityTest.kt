package com.example.mathgame

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityTest {

    @get:Rule
    val activityRule = ActivityScenarioRule(MainActivity::class.java)

    @Test
    fun checkDifficultySpinnerIsDisplayed() {
        onView(withId(R.id.spinnerDifficulty)).check(matches(isDisplayed()))
    }
    
    @Test
    fun checkGameModeSpinnerIsDisplayed() {
        onView(withId(R.id.spinnerGameMode)).check(matches(isDisplayed()))
    }
    
    @Test
    fun checkScoreBoardIsDisplayed() {
        onView(withId(R.id.scoreBoard)).check(matches(isDisplayed()))
    }
}
