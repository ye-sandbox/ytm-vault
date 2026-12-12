package dev.yesandbox.ytmvault.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

@Composable
actual fun NotificationPermissionCard(
    hasDownloadJobs: Boolean,
    modifier: Modifier,
) {
    if (!hasDownloadJobs || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

    val context = LocalContext.current
    var dismissed by rememberSaveable { mutableStateOf(false) }
    var isGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED,
        )
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission(),
        ) { granted ->
            isGranted = granted
            if (!granted) dismissed = true
        }

    if (dismissed || isGranted) return

    NotificationPermissionCardContent(
        onAllowClick = {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        },
        onDismissClick = { dismissed = true },
        modifier = modifier,
    )
}
