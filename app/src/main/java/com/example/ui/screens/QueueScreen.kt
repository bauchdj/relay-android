package com.example.ui.screens

import android.graphics.drawable.Drawable
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.db.QueueStepEntity
import com.example.data.db.ShareBatchWithDetails
import com.example.data.db.StepStatus
import com.example.ui.components.AppIconBadge
import com.example.ui.components.MediaThumbnail
import com.example.ui.components.StatusPill

@Composable
fun QueueScreen(
    batch: ShareBatchWithDetails?,
    selectedStepId: Long?,
    returnedFromExternalApp: Boolean,
    loadAppIcon: (String, String) -> Drawable?,
    onBack: () -> Unit,
    onSelectStep: (Long) -> Unit,
    onLaunchStep: (stepId: Long, useChooser: Boolean) -> Unit,
    onMarkStep: (stepId: Long, status: String) -> Unit,
    onCopyCaption: (String) -> Unit,
    onResendRemaining: () -> Unit,
    onRestartAll: () -> Unit,
    onStartNewBatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    if (batch == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Text("No active queue", style = MaterialTheme.typography.titleLarge)
                Button(onClick = onBack) {
                    Text(stringResource(R.string.return_home))
                }
            }
        }
        return
    }

    val orderedSteps = batch.orderedSteps
    val orderedMedia = batch.orderedMedia
    val totalSteps = orderedSteps.size
    val completedCount = orderedSteps.count { it.status != StepStatus.PENDING }
    val sentCount = orderedSteps.count { it.status == StepStatus.SENT }
    val skippedCount = orderedSteps.count { it.status == StepStatus.SKIPPED }
    val allFinished = totalSteps > 0 && completedCount == totalSteps

    val currentStep = orderedSteps.firstOrNull { it.id == selectedStepId }
        ?: orderedSteps.firstOrNull { it.status == StepStatus.PENDING }

    val progressFraction by animateFloatAsState(
        targetValue = if (totalSteps == 0) 0f else completedCount.toFloat() / totalSteps,
        animationSpec = spring(),
        label = "queue_progress"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("queue_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back and save progress"
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.queue_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${orderedMedia.size} ${if (orderedMedia.size == 1) "item" else "items"} staged",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (currentStep != null) {
                    TextButton(
                        onClick = { onLaunchStep(currentStep.id, true) },
                        modifier = Modifier.testTag("queue_system_sheet_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.open_share_sheet))
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Progress Card + Media Strip
                item(key = "progress_header") {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$sentCount of $totalSteps sent",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                StatusPill(
                                    text = when {
                                        allFinished -> "Complete"
                                        skippedCount > 0 -> "$skippedCount skipped"
                                        else -> "${totalSteps - completedCount} left"
                                    },
                                    containerColor = if (allFinished) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                    contentColor = if (allFinished) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    }
                                )
                            }

                            LinearProgressIndicator(
                                progress = { progressFraction },
                                color = if (allFinished) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )

                            if (orderedMedia.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(orderedMedia, key = { it.id }) { item ->
                                        MediaThumbnail(
                                            localPath = item.localPath,
                                            displayName = item.displayName,
                                            isVideo = item.mimeType.startsWith("video/"),
                                            size = 56.dp,
                                            cornerRadius = 10.dp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Active Step Hero OR Completion Summary
                item(key = "hero_section") {
                    AnimatedContent(
                        targetState = allFinished && currentStep == null,
                        label = "queue_hero_state"
                    ) { showDone ->
                        if (showDone) {
                            CompletionCard(
                                sentCount = sentCount,
                                skippedCount = skippedCount,
                                hasSkipped = skippedCount > 0,
                                onResendRemaining = onResendRemaining,
                                onRestartAll = onRestartAll,
                                onStartNewBatch = onStartNewBatch,
                                onReturnHome = onBack
                            )
                        } else if (currentStep != null) {
                            val stepIndex = orderedSteps.indexOfFirst { it.id == currentStep.id }
                            ActiveStepCard(
                                step = currentStep,
                                stepNumber = (stepIndex + 1).coerceAtLeast(1),
                                totalSteps = totalSteps,
                                caption = batch.batch.caption,
                                returnedFromExternalApp = returnedFromExternalApp,
                                loadAppIcon = loadAppIcon,
                                onLaunchTarget = { onLaunchStep(currentStep.id, false) },
                                onLaunchChooser = { onLaunchStep(currentStep.id, true) },
                                onMarkSent = { onMarkStep(currentStep.id, StepStatus.SENT) },
                                onSkip = { onMarkStep(currentStep.id, StepStatus.SKIPPED) },
                                onCopyCaption = { onCopyCaption(batch.batch.caption) }
                            )
                        }
                    }
                }

                // All Steps Checklist
                item(key = "steps_title") {
                    Text(
                        text = "Queue Steps",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                itemsIndexed(orderedSteps, key = { _, step -> step.id }) { index, step ->
                    val isSelected = currentStep?.id == step.id
                    QueueStepRow(
                        index = index,
                        step = step,
                        isActive = isSelected,
                        loadAppIcon = loadAppIcon,
                        onSelect = { onSelectStep(step.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveStepCard(
    step: QueueStepEntity,
    stepNumber: Int,
    totalSteps: Int,
    caption: String,
    returnedFromExternalApp: Boolean,
    loadAppIcon: (String, String) -> Drawable?,
    onLaunchTarget: () -> Unit,
    onLaunchChooser: () -> Unit,
    onMarkSent: () -> Unit,
    onSkip: () -> Unit,
    onCopyCaption: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.5.dp,
            color = if (returnedFromExternalApp) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.primary
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            if (returnedFromExternalApp) {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f)
                            } else {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                            },
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = if (returnedFromExternalApp) "Did it send?" else "Step $stepNumber of $totalSteps",
                    containerColor = if (returnedFromExternalApp) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer
                    },
                    contentColor = if (returnedFromExternalApp) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    }
                )
                if (step.status != StepStatus.PENDING) {
                    StatusPill(
                        text = if (step.status == StepStatus.SENT) "Marked Sent" else "Skipped",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AppIconBadge(
                    packageName = step.packageName,
                    activityName = step.activityName,
                    appName = step.appName,
                    loadIcon = loadAppIcon,
                    size = 56.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = step.label,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!step.label.equals(step.appName, ignoreCase = true)) {
                        Text(
                            text = "Opens ${step.appName} with media attached",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (caption.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = caption,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onCopyCaption,
                            modifier = Modifier.testTag("queue_copy_caption_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy caption",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = returnedFromExternalApp,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onMarkSent,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("mark_sent_next_button")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.mark_sent_next),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onLaunchTarget,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("retry_step_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.retry_step))
                        }
                        OutlinedButton(
                            onClick = onSkip,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("skip_step_button")
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.skip_step))
                        }
                    }
                }
            }

            if (!returnedFromExternalApp) {
                Button(
                    onClick = onLaunchTarget,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("send_step_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Send to ${step.label}",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onMarkSent,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("mark_sent_direct_button")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Mark Sent", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onSkip,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("skip_step_inline_button")
                    ) {
                        Text(stringResource(R.string.skip_step))
                    }
                    OutlinedButton(
                        onClick = onLaunchChooser,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("chooser_step_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Open system share sheet",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletionCard(
    sentCount: Int,
    skippedCount: Int,
    hasSkipped: Boolean,
    onResendRemaining: () -> Unit,
    onRestartAll: () -> Unit,
    onStartNewBatch: () -> Unit,
    onReturnHome: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Queue completed",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(36.dp)
                )
            }
            Text(
                text = stringResource(R.string.queue_complete_title),
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = buildString {
                    append("$sentCount sent")
                    if (skippedCount > 0) append(" • $skippedCount skipped")
                    append(". ")
                    append(stringResource(R.string.queue_complete_body))
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onStartNewBatch,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("start_new_batch_button")
            ) {
                Text(stringResource(R.string.start_new_batch))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (hasSkipped) {
                    FilledTonalButton(
                        onClick = onResendRemaining,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(stringResource(R.string.resend_remaining), maxLines = 1)
                    }
                } else {
                    FilledTonalButton(
                        onClick = onRestartAll,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Run Again")
                    }
                }
                OutlinedButton(
                    onClick = onReturnHome,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(stringResource(R.string.return_home), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun QueueStepRow(
    index: Int,
    step: QueueStepEntity,
    isActive: Boolean,
    loadAppIcon: (String, String) -> Drawable?,
    onSelect: () -> Unit
) {
    val isSent = step.status == StepStatus.SENT
    val isSkipped = step.status == StepStatus.SKIPPED

    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(16.dp),
        color = when {
            isActive -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            isSent -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
            else -> MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = when {
                isActive -> MaterialTheme.colorScheme.primary
                isSent -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("queue_step_row_${step.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isSent -> MaterialTheme.colorScheme.secondary
                            isActive -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSent) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Sent",
                        tint = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            AppIconBadge(
                packageName = step.packageName,
                activityName = step.activityName,
                appName = step.appName,
                loadIcon = loadAppIcon,
                size = 38.dp
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = step.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isSkipped) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!step.label.equals(step.appName, ignoreCase = true)) {
                    Text(
                        text = step.appName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            StatusPill(
                text = when {
                    isSent -> "Sent"
                    isSkipped -> "Skipped"
                    isActive -> "Active"
                    else -> "Up next"
                },
                containerColor = when {
                    isSent -> MaterialTheme.colorScheme.secondaryContainer
                    isSkipped -> MaterialTheme.colorScheme.surfaceVariant
                    isActive -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                },
                contentColor = when {
                    isSent -> MaterialTheme.colorScheme.onSecondaryContainer
                    isSkipped -> MaterialTheme.colorScheme.onSurfaceVariant
                    isActive -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}
