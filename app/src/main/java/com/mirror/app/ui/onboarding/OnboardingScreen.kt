package com.mirror.app.ui.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Female
import androidx.compose.material.icons.outlined.Male
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mirror.app.R
import com.mirror.app.data.onboarding.BiologyPool
import com.mirror.app.ui.theme.ChampagneRose
import com.mirror.app.ui.theme.ElevatedSurface
import com.mirror.app.ui.theme.MirrorCanvas
import com.mirror.app.ui.theme.MutedSilver
import com.mirror.app.ui.theme.ThroneGold
import com.mirror.app.ui.theme.WarmIvory

@Composable
fun OnboardingScreen(viewModel: OnboardingViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Surface(
        color = MirrorCanvas,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
            StepDots(
                current = state.step.ordinal,
                total = OnboardingStep.entries.size,
            )
            Spacer(Modifier.height(28.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                when (state.step) {
                    OnboardingStep.WELCOME -> WelcomeStep()
                    OnboardingStep.AGE -> AgeStep(state.ageConfirmed, viewModel::setAgeConfirmed)
                    OnboardingStep.NOTICE -> NoticeStep(state.noticeAccepted, viewModel::setNoticeAccepted)
                    OnboardingStep.POOL -> PoolStep(state.biologyPool, viewModel::setPool)
                    OnboardingStep.READY -> ReadyStep(state.biologyPool)
                }
            }

            Spacer(Modifier.height(20.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (state.step != OnboardingStep.WELCOME) {
                    OutlinedButton(
                        onClick = viewModel::back,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = WarmIvory),
                        border = BorderStroke(1.dp, MutedSilver.copy(alpha = 0.4f)),
                    ) {
                        Text(stringResource(R.string.back))
                    }
                }
                Button(
                    onClick = viewModel::next,
                    enabled = state.canContinue && !state.saving,
                    modifier = Modifier.weight(if (state.step == OnboardingStep.WELCOME) 1f else 1.4f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ThroneGold,
                        contentColor = MirrorCanvas,
                    ),
                ) {
                    Text(
                        text = when (state.step) {
                            OnboardingStep.READY -> stringResource(R.string.enter_mirror)
                            else -> stringResource(R.string.continue_label)
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun StepDots(current: Int, total: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(total) { index ->
            Box(
                modifier = Modifier
                    .height(4.dp)
                    .weight(1f)
                    .background(
                        color = if (index <= current) ThroneGold else ElevatedSurface,
                        shape = RoundedCornerShape(2.dp),
                    ),
            )
        }
    }
}

@Composable
private fun WelcomeStep() {
    Text(
        text = "MIRROR",
        style = MaterialTheme.typography.labelLarge,
        color = ThroneGold,
        letterSpacing = 4.sp,
    )
    Spacer(Modifier.height(12.dp))
    Text(
        text = stringResource(R.string.welcome_title),
        style = MaterialTheme.typography.displayLarge,
        color = WarmIvory,
    )
    Spacer(Modifier.height(16.dp))
    Text(
        text = stringResource(R.string.welcome_body),
        style = MaterialTheme.typography.bodyLarge,
        color = MutedSilver,
    )
    Spacer(Modifier.height(24.dp))
    MirrorCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = ChampagneRose,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.welcome_note),
                style = MaterialTheme.typography.bodyMedium,
                color = ChampagneRose,
            )
        }
    }
}

@Composable
private fun AgeStep(confirmed: Boolean, onConfirmed: (Boolean) -> Unit) {
    Text(
        text = stringResource(R.string.age_title),
        style = MaterialTheme.typography.headlineMedium,
        color = WarmIvory,
    )
    Spacer(Modifier.height(12.dp))
    Text(
        text = stringResource(R.string.age_body),
        style = MaterialTheme.typography.bodyLarge,
        color = MutedSilver,
    )
    Spacer(Modifier.height(24.dp))
    MirrorCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onConfirmed(!confirmed) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = confirmed,
                onCheckedChange = onConfirmed,
                colors = CheckboxDefaults.colors(
                    checkedColor = ThroneGold,
                    uncheckedColor = MutedSilver,
                    checkmarkColor = MirrorCanvas,
                ),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.age_confirm),
                style = MaterialTheme.typography.bodyLarge,
                color = WarmIvory,
            )
        }
    }
}

@Composable
private fun NoticeStep(accepted: Boolean, onAccepted: (Boolean) -> Unit) {
    Text(
        text = stringResource(R.string.notice_title),
        style = MaterialTheme.typography.headlineMedium,
        color = WarmIvory,
    )
    Spacer(Modifier.height(20.dp))

    NoticeRow(
        icon = Icons.Outlined.AutoAwesome,
        title = stringResource(R.string.notice_ai_title),
        body = stringResource(R.string.notice_ai_body),
    )
    Spacer(Modifier.height(16.dp))
    NoticeRow(
        icon = Icons.Outlined.WarningAmber,
        title = stringResource(R.string.notice_mistakes_title),
        body = stringResource(R.string.notice_mistakes_body),
    )
    Spacer(Modifier.height(16.dp))
    NoticeRow(
        icon = Icons.Outlined.Public,
        title = stringResource(R.string.notice_public_title),
        body = stringResource(R.string.notice_public_body),
    )

    Spacer(Modifier.height(24.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onAccepted(!accepted) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = accepted,
            onCheckedChange = onAccepted,
            colors = CheckboxDefaults.colors(
                checkedColor = ThroneGold,
                uncheckedColor = MutedSilver,
                checkmarkColor = MirrorCanvas,
            ),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.notice_accept),
            style = MaterialTheme.typography.bodyLarge,
            color = WarmIvory,
        )
    }
}

@Composable
private fun NoticeRow(icon: ImageVector, title: String, body: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ThroneGold,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = WarmIvory,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSilver,
            )
        }
    }
}

@Composable
private fun PoolStep(selected: BiologyPool?, onSelect: (BiologyPool) -> Unit) {
    Text(
        text = stringResource(R.string.pool_title),
        style = MaterialTheme.typography.headlineMedium,
        color = WarmIvory,
    )
    Spacer(Modifier.height(12.dp))
    Text(
        text = stringResource(R.string.pool_body),
        style = MaterialTheme.typography.bodyLarge,
        color = MutedSilver,
    )
    Spacer(Modifier.height(24.dp))

    PoolCard(
        title = stringResource(R.string.pool_male),
        body = stringResource(R.string.pool_male_body),
        icon = Icons.Outlined.Male,
        selected = selected == BiologyPool.MALE,
        onClick = { onSelect(BiologyPool.MALE) },
    )
    Spacer(Modifier.height(12.dp))
    PoolCard(
        title = stringResource(R.string.pool_female),
        body = stringResource(R.string.pool_female_body),
        icon = Icons.Outlined.Female,
        selected = selected == BiologyPool.FEMALE,
        onClick = { onSelect(BiologyPool.FEMALE) },
    )
}

@Composable
private fun PoolCard(
    title: String,
    body: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = if (selected) ThroneGold.copy(alpha = 0.12f) else ElevatedSurface,
                shape = RoundedCornerShape(20.dp),
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) ThroneGold else MutedSilver.copy(alpha = 0.25f),
                shape = RoundedCornerShape(20.dp),
            )
            .clickable(onClick = onClick)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) ThroneGold else MutedSilver,
            modifier = Modifier.size(28.dp),
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = WarmIvory,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSilver,
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = ThroneGold,
            )
        }
    }
}

@Composable
private fun ReadyStep(pool: BiologyPool?) {
    Text(
        text = stringResource(R.string.ready_title),
        style = MaterialTheme.typography.headlineMedium,
        color = WarmIvory,
    )
    Spacer(Modifier.height(12.dp))
    Text(
        text = stringResource(R.string.ready_body),
        style = MaterialTheme.typography.bodyLarge,
        color = MutedSilver,
    )
    Spacer(Modifier.height(24.dp))
    MirrorCard {
        Text(
            text = "POOL",
            style = MaterialTheme.typography.labelLarge,
            color = ThroneGold,
            letterSpacing = 2.sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = when (pool) {
                BiologyPool.MALE -> stringResource(R.string.pool_male)
                BiologyPool.FEMALE -> stringResource(R.string.pool_female)
                null -> "—"
            },
            style = MaterialTheme.typography.headlineMedium,
            color = WarmIvory,
        )
    }
}

@Composable
private fun MirrorCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ElevatedSurface, RoundedCornerShape(20.dp))
            .border(1.dp, ThroneGold.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
            .padding(20.dp),
        content = content,
    )
}
