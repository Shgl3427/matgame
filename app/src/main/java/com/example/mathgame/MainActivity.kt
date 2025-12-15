package com.example.mathgame

import android.animation.ValueAnimator
import android.content.ClipData
import android.content.ClipDescription
import android.os.Build
import android.os.Bundle
import android.view.DragEvent
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.airbnb.lottie.LottieAnimationView
import com.bumptech.glide.Glide
import com.example.mathgame.databinding.ActivityMainBinding
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: GameViewModel by viewModels()
    
    // Track previous state to optimize rendering
    private var lastSlot1 = ""
    private var lastSlot2 = ""
    private var lastSlot3 = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupStartScreen()
        setupKeypad()
        setupDragDrop()
        setupObservers()
        
        // Load Equals GIF once
        Glide.with(this).asGif().load(R.raw.equals).into(binding.imgEquals)
        
        binding.btnCheck.setOnClickListener {
            viewModel.checkAnswer()
        }
        
        binding.btnContinue.setOnClickListener {
            binding.btnContinue.visibility = View.INVISIBLE
             // Hide Check button? It will be handled by observer
            viewModel.startNewLevel()
        }
    }

    private fun setupStartScreen() {
        binding.btnEasy.setOnClickListener { selectDifficulty(DifficultyRange.EASY) }
        binding.btnMedium.setOnClickListener { selectDifficulty(DifficultyRange.MEDIUM) }
        binding.btnHard.setOnClickListener { selectDifficulty(DifficultyRange.HARD) }
    }

    private fun selectDifficulty(diff: DifficultyRange) {
        viewModel.selectDifficulty(diff)
        binding.startScreenOverlay.visibility = View.GONE
        binding.tvDifficultyLabel.text = when(diff) {
            DifficultyRange.EASY -> "K"
            DifficultyRange.MEDIUM -> "O"
            DifficultyRange.HARD -> "Z"
            else -> ""
        }
    }

    private fun dpToPx(dp: Int): Int = (dp * resources.displayMetrics.density).toInt()

    private fun setupKeypad() {
        // Reduced size to fit vertically
        val sizePx = dpToPx(55) 
        val marginPx = dpToPx(4)
        
        val opsMap = mapOf(
            "+" to R.raw.addition,
            "-" to R.raw.subtraction,
            "x" to R.raw.multiplication,
            "÷" to R.raw.division
        )
        
        for ((op, resId) in opsMap) {
            val img = ImageView(this)
            Glide.with(this).asGif().load(resId).into(img)
            
            val params = LinearLayout.LayoutParams(sizePx, sizePx)
            params.setMargins(marginPx, 0, marginPx, 0)
            img.layoutParams = params
            img.scaleType = ImageView.ScaleType.FIT_CENTER
            
            img.setBackgroundResource(R.drawable.bg_square_yellow)
            img.setPadding(8, 8, 8, 8)
            
            makeDraggable(img, op)
            binding.operatorsRow.addView(img)
        }

        // Digits Grid (1-9 then 0)
        val digits = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 0)
        for ((index, digit) in digits.withIndex()) {
            val lottie = LottieAnimationView(this)
            val resName = "colourfull_number_$digit"
            val resId = resources.getIdentifier(resName, "raw", packageName)
            if (resId != 0) {
                lottie.setAnimation(resId)
                lottie.repeatCount = ValueAnimator.INFINITE
                lottie.playAnimation()
            }
            
            val params = GridLayout.LayoutParams()
            params.width = sizePx
            params.height = sizePx
            params.setMargins(marginPx, marginPx, marginPx, marginPx)
            
            if (digit == 0) {
                params.rowSpec = GridLayout.spec(3)
                params.columnSpec = GridLayout.spec(1)
            }
            
            lottie.layoutParams = params
            makeDraggable(lottie, digit.toString())
            binding.digitsGrid.addView(lottie)
        }
    }

    private fun makeDraggable(view: View, clipText: String) {
        view.setOnLongClickListener { v ->
            val item = ClipData.Item(clipText)
            val mimeTypes = arrayOf(ClipDescription.MIMETYPE_TEXT_PLAIN)
            val data = ClipData(clipText, mimeTypes, item)
            
            // Custom shadow builder to ensure visibility especially for Lottie
            val shadow = object : View.DragShadowBuilder(v) {
                override fun onProvideShadowMetrics(outShadowSize: android.graphics.Point, outShadowTouchPoint: android.graphics.Point) {
                    val width = v.width
                    val height = v.height
                    outShadowSize.set(width, height)
                    outShadowTouchPoint.set(width / 2, height / 2)
                }

                override fun onDrawShadow(canvas: android.graphics.Canvas) {
                    v.draw(canvas)
                }
            }
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                v.startDragAndDrop(data, shadow, v, 0)
            } else {
                v.startDrag(data, shadow, v, 0)
            }
            true
        }
    }

    private fun setupDragDrop() {
        // Slot 1: Digits
        binding.slot1.setOnDragListener { _, event ->
             handleDrop(event) { text ->
                 if (text.all { it.isDigit() }) viewModel.onDigitDropped(text, true)
             }
        }
        
        // Slot 2: Operators
        binding.slot2.setOnDragListener { _, event ->
             handleDrop(event) { text ->
                 if (text in listOf("+", "-", "x", "÷")) viewModel.onOperatorDropped(text)
             }
        }
        
        // Slot 3: Digits
        binding.slot3.setOnDragListener { _, event ->
             handleDrop(event) { text ->
                 if (text.all { it.isDigit() }) viewModel.onDigitDropped(text, false)
             }
        }
        
        // Trash handler
        binding.imgTrash.setOnDragListener { _, event ->
             if (event.action == DragEvent.ACTION_DROP) {
                 val content = event.clipData.getItemAt(0).text.toString()
                 if (content.startsWith("slot")) { // e.g. slot1
                      val slotName = content.split("_")[0]
                      viewModel.clearSlot(slotName)
                 }
                 true
             } else true
        }
        
        // Slot clears manually? The Drag starts from slots implies we can clear them.
        makeSlotDraggable(binding.slot1, "slot1")
        makeSlotDraggable(binding.slot2, "slot2")
        makeSlotDraggable(binding.slot3, "slot3")
    }
    
    private fun makeSlotDraggable(view: View, slotName: String) {
        view.setOnLongClickListener { v ->
             // Only drag if not empty. How to check? View specific?
             // Since slots are now Containers (FrameLayout) or ImageView, we check logic in ViewModel?
             // Or check if view has children / drawable?
             // Simplest: just allow drag, ViewModel handles clear.
             
             val clipText = "${slotName}_content" 
             val item = ClipData.Item(clipText)
             val data = ClipData(clipText, arrayOf(ClipDescription.MIMETYPE_TEXT_PLAIN), item)
             // Custom shadow builder
             val shadow = object : View.DragShadowBuilder(v) {
                 override fun onProvideShadowMetrics(outShadowSize: android.graphics.Point, outShadowTouchPoint: android.graphics.Point) {
                     val width = v.width
                     val height = v.height
                     outShadowSize.set(width, height)
                     outShadowTouchPoint.set(width / 2, height / 2)
                 }
                 override fun onDrawShadow(canvas: android.graphics.Canvas) {
                     v.draw(canvas)
                 }
             }

             if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                v.startDragAndDrop(data, shadow, v, 0)
            } else {
                v.startDrag(data, shadow, v, 0)
            }
            true
        }
    }

    private fun handleDrop(event: DragEvent, onDrop: (String) -> Unit): Boolean {
        return when(event.action) {
            DragEvent.ACTION_DROP -> {
                val text = event.clipData.getItemAt(0).text.toString()
                if (!text.startsWith("slot")) {
                    onDrop(text)
                }
                true
            }
            else -> true
        }
    }

    private fun setupObservers() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    // 1. Render Slot 1 Digits
                    if (state.slot1 != lastSlot1) {
                        lastSlot1 = state.slot1
                        renderDigits(binding.slot1, state.slot1)
                    }
                    
                    // 2. Render Slot 2 Operator GIF
                    if (state.slot2 != lastSlot2) {
                        lastSlot2 = state.slot2
                        renderOperator(binding.slot2, state.slot2)
                    }
                    
                    // 3. Render Slot 3 Digits
                    if (state.slot3 != lastSlot3) {
                        lastSlot3 = state.slot3
                        renderDigits(binding.slot3, state.slot3)
                    }

                    binding.slotResult.text = if (state.targetNumber == 0) "?" else state.targetNumber.toString()
                    binding.tvTimer.text = state.timeLeft.toString()
                    
                    binding.heart1.isVisible = state.lives >= 1
                    binding.heart2.isVisible = state.lives >= 2
                    binding.heart3.isVisible = state.lives >= 3
                    
                    updateGif(state.gifState)

                    binding.btnCheck.isVisible = state.isGameActive && !state.showContinue
                    binding.btnContinue.isVisible = state.showContinue
                    
                    if (!state.isGameActive && state.targetNumber > 0 && state.lives == 0) {
                        Toast.makeText(this@MainActivity, "Oyun Bitti! Ana menüye dönülüyor...", Toast.LENGTH_SHORT).show()
                        binding.startScreenOverlay.visibility = View.VISIBLE
                    }
                }
            }
        }
    }
    
    private fun renderDigits(container: FrameLayout, numberStr: String) {
        container.removeAllViews()
        if (numberStr.isEmpty()) return
        
        // Use weight sum to let digits fill the space
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.HORIZONTAL
        layout.gravity = Gravity.CENTER
        layout.weightSum = numberStr.length.toFloat()
        
        for (char in numberStr) {
            val lottie = LottieAnimationView(this)
            val resName = "colourfull_number_$char"
            val resId = resources.getIdentifier(resName, "raw", packageName)
            if (resId != 0) {
                lottie.setAnimation(resId)
                lottie.repeatCount = ValueAnimator.INFINITE
                lottie.playAnimation()
            }
            // Use weight 1f to fill height/width proportionally
            val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            layout.addView(lottie, params)
        }
        
        // Frame layout matches parent (90dp)
        val frameParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        container.addView(layout, frameParams)
    }
    
    private fun renderOperator(view: ImageView, op: String) {
        if (op.isEmpty()) {
            view.setImageDrawable(null)
            return
        }
        val resId = when(op) {
            "+" -> R.raw.addition
            "-" -> R.raw.subtraction
            "x", "*" -> R.raw.multiplication
            "÷", "/" -> R.raw.division
            else -> null
        }
        if (resId != null) {
            Glide.with(this).asGif().load(resId).into(view)
        } else {
            // Fallback if odd char
            view.setImageDrawable(null) 
        }
    }
    
    private var lastGifState: GifState? = null
    
    private fun updateGif(state: GifState) {
        if (state == lastGifState) return
        lastGifState = state
        
        val resId = when(state) {
            GifState.IDLE -> R.raw.idle
            GifState.YES -> R.raw.yes
            GifState.NO -> R.raw.no
        }
        Glide.with(this).asGif().load(resId).into(binding.imgFeedbackGif)
    }
}
