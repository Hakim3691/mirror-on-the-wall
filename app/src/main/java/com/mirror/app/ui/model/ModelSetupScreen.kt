package com.mirror.app.ui.model

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mirror.app.R
import com.mirror.app.data.model.ModelArtifact
import com.mirror.app.data.model.ModelManifest
import com.mirror.app.data.model.ModelSetupState
import com.mirror.app.ui.theme.AmberAdjust
import com.mirror.app.ui.theme.ElevatedSurface
import com.mirror.app.ui.theme.EmeraldReady
import com.mirror.app.ui.theme.MirrorCanvas
import com.mirror.app.ui.theme.MutedSilver
import com.mirror.app.ui.theme.ThroneGold
import com.mirror.app.ui.theme.WarmIvory
import java.util.Locale

private enum class ArtifactStatus {
    INSTALLED,
    MISSING,
    DOWNLOADING,
    QUEUED,
}

@Composable
fun ModelSetupScreen(viewModel: ModelSetupViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val missing = (state as? ModelSetupState.Missing)?.missing.orEmpty()
    val downloadingName = (state as? ModelSetupState.Downloading)?.currentName

    fun statusFor(artifact: ModelArtifact): ArtifactStatus = when {
        state is ModelSetupState.Ready -> ArtifactStatus.INSTALLED
        state is ModelSetupState.Missing ->
            if (artifact in missing) ArtifactStatus.MISSING else ArtifactStatus.INSTALLED
        state is ModelSetupState.Downloading ->
            if (artifact.displayName == downloadingName) ArtifactStatus.DOWNLOADING else ArtifactStatus.QUEUED
        else -> ArtifactStatus.QUEUED
    }

    Surface(
        color = MirrorCanvas,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(24.dp),
        ) {
            Text(
                text = "MIRROR",
                style = MaterialTheme.typography.labelLarge,
                color = ThroneGold,
                letterSpacing = 4.sp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.models_title),
                style = MaterialTheme.typography.headlineMedium,
                color = WarmIvory,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.models_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MutedSilver,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.models_total, formatBytes(ModelManifest.totalBytes)),
                style = MaterialTheme.typography.labelLarge,
                color = ThroneGold,
            )
            Spacer(Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ModelManifest.artifacts.forEach { artifact ->
                    ArtifactRow(artifact = artifact, status = statusFor(artifact))
                }
            }

            Spacer(Modifier.height(16.dp))

            when (val current = state) {
                ModelSetupState.Checking -> {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = ThroneGold,
                        trackColor = ElevatedSurface,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.models_checking),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSilver,
                    )
                }

                is ModelSetupState.Missing -> {
                    Button(
                        onClick = viewModel::download,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ThroneGold,
                            contentColor = MirrorCanvas,
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.models_download),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                is ModelSetupState.Downloading -> {
                    LinearProgressIndicator(
                        progress = { current.progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = ThroneGold,
                        trackColor = ElevatedSurface,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.models_downloading, current.currentName),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSilver,
                    )
                }

                is ModelSetupState.Error -> {
                    Text(
                        text = stringResource(R.string.models_error, current.message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AmberAdjust,
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = viewModel::retry,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ThroneGold,
                            contentColor = MirrorCanvas,
                        ),
                    ) {
                        Text(stringResource(R.string.models_retry))
                    }
                }

                ModelSetupState.Ready -> {
                    Text(
                        text = stringResource(R.string.models_ready),
                        style = MaterialTheme.typography.bodyLarge,
                        color = EmeraldReady,
                    )
                }
            }

            TextButton(
                onClick = { viewModel.enqueueBackground(context) },
                colors = ButtonDefaults.textButtonColors(contentColor = MutedSilver),
            ) {
                Text(stringResource(R.string.models_background))
            }
        }
    }
}

@Composable
private fun ArtifactRow(artifact: ModelArtifact, status: ArtifactStatus) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ElevatedSurface, RoundedCornerShape(16.dp))
            .border(1.dp, MutedSilver.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = when (status) {
                ArtifactStatus.INSTALLED -> Icons.Outlined.CheckCircle
                ArtifactStatus.MISSING -> Icons.Outlined.CloudDownload
                ArtifactStatus.DOWNLOADING -> Icons.Outlined.Download
                ArtifactStatus.QUEUED -> Icons.Outlined.Schedule
            },
            contentDescription = null,
            tint = when (status) {
                ArtifactStatus.INSTALLED -> EmeraldReady
                ArtifactStatus.MISSING -> MutedSilver
                ArtifactStatus.DOWNLOADING -> ThroneGold
                ArtifactStatus.QUEUED -> MutedSilver
            },
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = artifact.displayName,
                style = MaterialTheme.typography.bodyLarge,
                color = WarmIvory,
            )
            Text(
                text = stringResource(R.string.models_license, artifact.license),
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSilver,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = when (status) {
                ArtifactStatus.INSTALLED -> stringResource(R.string.models_installed)
                ArtifactStatus.MISSING -> stringResource(R.string.models_missing)
                ArtifactStatus.DOWNLOADING -> stringResource(R.string.models_downloading_short)
                ArtifactStatus.QUEUED -> stringResource(R.string.models_queued)
            },
            style = MaterialTheme.typography.labelLarge,
            color = when (status) {
                ArtifactStatus.INSTALLED -> EmeraldReady
                ArtifactStatus.DOWNLOADING -> ThroneGold
                else -> MutedSilver
            },
        )
    }
}

private fun formatBytes(bytes: Long): String {
    val megabytes = bytes / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", megabytes)
}
