package com.patronhubdevs.patroncalc

import android.graphics.Color
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import com.patronhubdevs.patroncalc.ui.CalcViewModel
import com.patronhubdevs.patroncalc.ui.PatronCalcApp
import com.patronhubdevs.patroncalc.ui.Themes

class MainActivity : ComponentActivity() {
    private val vm: CalcViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val dark = Themes.isDark(vm.theme, isSystemInDarkTheme())
            // System bar icon contrast follows the in-app theme, not only the OS theme.
            DisposableEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            val view = LocalView.current
            SideEffect { view.keepScreenOn = vm.keepScreenOn }
            PatronCalcApp(vm)
        }
    }

    override fun onPause() {
        vm.save()
        super.onPause()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean =
        vm.onHardwareKey(keyCode, event) || super.onKeyDown(keyCode, event)
}
