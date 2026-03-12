package com.example.timeismoney.service

import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.*
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.timeismoney.ui.theme.TimeIsMoneyTheme
import com.example.timeismoney.ui.FullScreenWakeUp // 确保路径匹配
import kotlinx.coroutines.delay

class AnchorFloatingService : LifecycleService(), SavedStateRegistryOwner {

    private lateinit var windowManager: WindowManager
    private var composeView: ComposeView? = null

    // 实现 SavedStateRegistryOwner 接口
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry = savedStateRegistryController.savedStateRegistry

    private fun updateWindowLocation(x: Int, y: Int) {
        smallWindowParams.x = x
        smallWindowParams.y = y
        if (composeView?.isAttachedToWindow == true) {
            windowManager.updateViewLayout(composeView, smallWindowParams)
        }
    }
    private val smallWindowParams by lazy {
        WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 100
            y = 300 // 初始位置靠上一点
        }
    }

    private val fullScreenParams by lazy {
        WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        setupComposeView()
    }
    private fun updateWindowLocation(deltaX: Float, deltaY: Float) {
        // 将偏移量累加到当前的坐标中
        smallWindowParams.x += deltaX.toInt()
        smallWindowParams.y += deltaY.toInt()

        // 只有在小窗模式下才更新位置
        if (composeView?.isAttachedToWindow == true) {
            windowManager.updateViewLayout(composeView, smallWindowParams)
        }
    }

    private fun setupComposeView() {
        composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@AnchorFloatingService)
            setViewTreeSavedStateRegistryOwner(this@AnchorFloatingService)
            setViewTreeViewModelStoreOwner(object : ViewModelStoreOwner {
                override val viewModelStore = ViewModelStore()
            })

            setContent {
                TimeIsMoneyTheme {
                    FloatingLauncherContent(
                        onExpand = { updateWindowParams(fullScreenParams) },
                        onCollapse = { updateWindowParams(smallWindowParams) },
                        onClose = { stopSelf() },
                        onMove = { dx, dy -> updateWindowLocation(dx, dy) }
                    )
                }
            }
        }
        windowManager.addView(composeView, smallWindowParams)
    }

    private fun updateWindowParams(params: WindowManager.LayoutParams) {
        if (composeView?.isAttachedToWindow == true) {
            windowManager.updateViewLayout(composeView, params)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        composeView?.let {
            if (it.isAttachedToWindow) windowManager.removeView(it)
        }
    }

    override fun onBind(intent: Intent): android.os.IBinder? {
        super.onBind(intent)
        return null
    }
}

@Composable
fun FloatingLauncherContent(
    onExpand: () -> Unit,
    onCollapse: () -> Unit,
    onMove: (Int, Int) -> Unit,
    onClose: () -> Unit
) {
    var isRunning by remember { mutableStateOf(false) }
    var timerState by remember { mutableStateOf(5) }
    var showWakeUpCall by remember { mutableStateOf(false) }
    var offsetX by remember { mutableStateOf(100f) }
    var offsetY by remember { mutableStateOf(300f) }

    LaunchedEffect(isRunning) {
        if (isRunning) {
            onExpand()
            timerState = 5
            while (timerState > 0) {
                delay(1000L)
                timerState--
            }
            showWakeUpCall = true
        }
    }

    if (!isRunning) {
        // 形态 A：小浮窗 (建议给 Box 加一个阴影或边框更明显)
        Surface(
            modifier = Modifier
                .size(56.dp)
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        offsetX += dragAmount.x
                        offsetY += dragAmount.y
                        // 将 Compose 的位移同步给系统窗口
                        onMove(offsetX.toInt(), offsetY.toInt())
                    }
                }
                .clickable { isRunning = true },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.error,
            shadowElevation = 8.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.ElectricBolt, contentDescription = null, tint = Color.White)
            }
        }
    } else if (showWakeUpCall) {
        // 形态 B：全屏拦截
        FullScreenWakeUp(
            message = "现在就去做，别再做算法的奴隶！",
            onActionClicked = { onClose() }
        )
    } else {
        // 倒计时阶段
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Black.copy(0.85f)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("脱离引力中...", color = Color.White, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "$timerState",
                    fontSize = 120.sp,
                    color = Color.Red,
                    fontWeight = FontWeight.Black
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = {
                        isRunning = false
                        onCollapse()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.2f))
                ) {
                    Text("取消记录 (回到现实)", color = Color.White)
                }
            }
        }
    }
}