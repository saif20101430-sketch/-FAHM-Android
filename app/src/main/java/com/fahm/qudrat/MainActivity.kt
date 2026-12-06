package com.fahm.qudrat

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fahm.qudrat.ui.FahmAppRoot
import com.fahm.qudrat.ui.FahmViewModel
import com.fahm.qudrat.ui.theme.FahmTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: FahmViewModel = viewModel()
            val settings by vm.settings.collectAsState()

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                FahmTheme(darkTheme = settings.darkMode) {
                    FahmAppRoot(vm = vm)
                }
            }
        }
    }
}
