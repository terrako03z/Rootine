package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.savedstate.compose.LocalSavedStateRegistryOwner
import com.rootine.app.notifications.NotificationHelper
import com.rootine.app.ui.DeepLinkEvent
import com.rootine.app.ui.RootineAppScaffold
import com.rootine.app.ui.RootineViewModel
import com.rootine.app.ui.components.RootineLanguages
import com.rootine.app.ui.theme.RootineTheme

class MainActivity : ComponentActivity() {
    private val viewModel: RootineViewModel by viewModels()
    private val pendingDeepLink = mutableStateOf<DeepLinkEvent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val deepLink by pendingDeepLink
            val baseContext = LocalContext.current
            val (localizedContext, localizedConfig) = remember(baseContext, settings.languageCode) {
                RootineLanguages.wrapContext(baseContext, settings.languageCode)
            }
            val layoutDirection = remember(settings.languageCode) {
                RootineLanguages.layoutDirectionFor(settings.languageCode)
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedConfig,
                LocalLayoutDirection provides layoutDirection,
                LocalActivityResultRegistryOwner provides this@MainActivity,
                LocalOnBackPressedDispatcherOwner provides this@MainActivity,
                LocalLifecycleOwner provides this@MainActivity,
                LocalViewModelStoreOwner provides this@MainActivity,
                LocalSavedStateRegistryOwner provides this@MainActivity
            ) {
                RootineTheme(
                    themeMode = settings.themeMode,
                    dynamicColor = settings.dynamicColor,
                    paletteKey = settings.paletteKey
                ) {
                    RootineAppScaffold(
                        viewModel = viewModel,
                        deepLinkEvent = deepLink,
                        onDeepLinkConsumed = { pendingDeepLink.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissions()
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            NotificationHelper.ACTION_NEW_ROUTINE -> {
                pendingDeepLink.value = DeepLinkEvent(target = "new_routine")
                return
            }
            NotificationHelper.ACTION_OPEN_ACTIVE -> {
                pendingDeepLink.value = DeepLinkEvent(target = "active")
                return
            }
        }

        val target = intent.getStringExtra(NotificationHelper.EXTRA_NAV_TARGET) ?: return
        pendingDeepLink.value = DeepLinkEvent(
            target = target,
            routineId = intent.getLongExtra(NotificationHelper.EXTRA_ROUTINE_ID, 0L),
            executionId = intent.getLongExtra(NotificationHelper.EXTRA_EXECUTION_ID, 0L),
            taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, 0L),
            attachmentId = intent.getLongExtra(NotificationHelper.EXTRA_ATTACHMENT_ID, 0L)
        )
    }
}
