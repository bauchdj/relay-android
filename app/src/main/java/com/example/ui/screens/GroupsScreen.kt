package com.example.ui.screens

import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.db.ShareGroupWithDestinations
import com.example.data.repository.DestinationSlot
import com.example.share.ShareTargetApp
import com.example.ui.components.AppIconBadge
import com.example.ui.components.StatusPill
import com.example.ui.displayTitle
import com.example.ui.util.GroupColorOptions
import com.example.ui.util.GroupIconOptions
import com.example.ui.util.groupColorForKey
import com.example.ui.util.groupIconForKey

@Composable
fun GroupsScreen(
    groups: List<ShareGroupWithDestinations>,
    discoveredApps: List<ShareTargetApp>,
    loadAppIcon: (String, String) -> Drawable?,
    onLoadGroup: (ShareGroupWithDestinations) -> Unit,
    onSaveGroup: (existingId: Long, name: String, colorKey: String, iconKey: String, slots: List<DestinationSlot>) -> Unit,
    onDuplicateGroup: (ShareGroupWithDestinations) -> Unit,
    onDeleteGroup: (ShareGroupWithDestinations) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingGroup by remember { mutableStateOf<ShareGroupWithDestinations?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var pendingDeleteGroup by remember { mutableStateOf<ShareGroupWithDestinations?>(null) }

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
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "groups_header") {
                    Column {
                        Text(
                            text = stringResource(R.string.groups_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.groups_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (groups.isEmpty()) {
                    item(key = "groups_empty") {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_empty_groups),
                                    contentDescription = "Create saved destination groups",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                                Text(
                                    text = stringResource(R.string.empty_groups_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = stringResource(R.string.empty_groups_body),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = {
                                        editingGroup = null
                                        showEditor = true
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("empty_create_group_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.create_group))
                                }
                            }
                        }
                    }
                } else {
                    items(items = groups, key = { it.group.id }) { item ->
                        GroupCard(
                            item = item,
                            loadAppIcon = loadAppIcon,
                            onLoad = { onLoadGroup(item) },
                            onEdit = {
                                editingGroup = item
                                showEditor = true
                            },
                            onDuplicate = { onDuplicateGroup(item) },
                            onDelete = { pendingDeleteGroup = item }
                        )
                    }
                }
            }
        }

        if (groups.isNotEmpty()) {
            FloatingActionButton(
                onClick = {
                    editingGroup = null
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
                    .testTag("create_group_fab")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.create_group)
                )
            }
        }
    }

    if (showEditor) {
        GroupEditorSheet(
            initialGroup = editingGroup,
            discoveredApps = discoveredApps,
            loadAppIcon = loadAppIcon,
            onDismiss = { showEditor = false },
            onSave = { name, colorKey, iconKey, slots ->
                onSaveGroup(editingGroup?.group?.id ?: 0L, name, colorKey, iconKey, slots)
                showEditor = false
            }
        )
    }

    pendingDeleteGroup?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteGroup = null },
            title = { Text("Delete \"${target.group.name}\"?") },
            text = { Text("This removes the saved destination list. Your recent share batches won't be affected.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteGroup(target)
                        pendingDeleteGroup = null
                    }
                ) {
                    Text(stringResource(R.string.delete_group))
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { pendingDeleteGroup = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun GroupCard(
    item: ShareGroupWithDestinations,
    loadAppIcon: (String, String) -> Drawable?,
    onLoad: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = groupColorForKey(item.group.colorKey)
    val ordered = item.orderedDestinations

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("group_card_${item.group.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = groupIconForKey(item.group.iconKey),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.group.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${ordered.size} ${if (ordered.size == 1) "destination" else "destinations"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    text = "${ordered.size} steps",
                    containerColor = accent.copy(alpha = 0.14f),
                    contentColor = accent
                )
            }

            // Destination chips & icon preview
            if (ordered.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.width(((ordered.take(4).size - 1) * 20 + 34).dp).height(34.dp)) {
                        ordered.take(4).forEachIndexed { idx, dest ->
                            AppIconBadge(
                                packageName = dest.packageName,
                                activityName = dest.activityName,
                                appName = dest.appName,
                                loadIcon = loadAppIcon,
                                size = 34.dp,
                                modifier = Modifier
                                    .offset(x = (idx * 20).dp)
                                    .border(2.dp, MaterialTheme.colorScheme.surface, RoundedCornerShape(10.dp))
                            )
                        }
                    }
                    Text(
                        text = ordered.joinToString(" · ") { it.label },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit ${item.group.name}",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = onDuplicate) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Duplicate ${item.group.name}",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete ${item.group.name}",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onLoad,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("use_group_button_${item.group.id}")
                ) {
                    Text(stringResource(R.string.load_group))
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GroupEditorSheet(
    initialGroup: ShareGroupWithDestinations?,
    discoveredApps: List<ShareTargetApp>,
    loadAppIcon: (String, String) -> Drawable?,
    onDismiss: () -> Unit,
    onSave: (name: String, colorKey: String, iconKey: String, slots: List<DestinationSlot>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(initialGroup?.group?.name.orEmpty()) }
    var colorKey by remember { mutableStateOf(initialGroup?.group?.colorKey ?: "cobalt") }
    var iconKey by remember { mutableStateOf(initialGroup?.group?.iconKey ?: "group") }
    var search by remember { mutableStateOf("") }
    var customLabelInput by remember { mutableStateOf("") }

    val selectedSlots = remember {
        mutableStateListOf<DestinationSlot>().apply {
            initialGroup?.orderedDestinations?.forEach {
                add(
                    DestinationSlot(
                        label = it.label,
                        packageName = it.packageName,
                        activityName = it.activityName,
                        appName = it.appName
                    )
                )
            }
        }
    }

    val filteredApps = remember(search, discoveredApps) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) discoveredApps
        else discoveredApps.filter {
            it.appName.lowercase().contains(q) || it.activityLabel.lowercase().contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initialGroup == null) {
                        stringResource(R.string.create_group)
                    } else {
                        stringResource(R.string.edit_group)
                    },
                    style = MaterialTheme.typography.headlineSmall
                )
                Button(
                    onClick = { onSave(name, colorKey, iconKey, selectedSlots.toList()) },
                    enabled = name.isNotBlank() && selectedSlots.isNotEmpty(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("save_group_button")
                ) {
                    Text("Save")
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Group Name (e.g. Family, Work)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("group_name_input")
            )

            // Color selector
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(GroupColorOptions) { option ->
                    val selected = option.key == colorKey
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(option.color)
                            .border(
                                width = if (selected) 3.dp else 0.dp,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable { colorKey = option.key }
                    )
                }
            }

            // Icon selector
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GroupIconOptions) { option ->
                    val selected = option.key == iconKey
                    val accent = groupColorForKey(colorKey)
                    Surface(
                        onClick = { iconKey = option.key },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            if (selected) 1.5.dp else 0.dp,
                            if (selected) accent else Color.Transparent
                        ),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = option.label,
                                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (selectedSlots.isNotEmpty()) {
                    item(key = "selected_header") {
                        Text(
                            text = "Order in Group (${selectedSlots.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(selectedSlots.size, key = { "slot_${selectedSlots[it].id}" }) { index ->
                        val slot = selectedSlots[index]
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${index + 1}.",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                AppIconBadge(
                                    packageName = slot.packageName,
                                    activityName = slot.activityName,
                                    appName = slot.appName,
                                    loadIcon = loadAppIcon,
                                    size = 30.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = slot.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        if (index > 0) {
                                            val item = selectedSlots.removeAt(index)
                                            selectedSlots.add(index - 1, item)
                                        }
                                    },
                                    enabled = index > 0
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = {
                                        if (index < selectedSlots.lastIndex) {
                                            val item = selectedSlots.removeAt(index)
                                            selectedSlots.add(index + 1, item)
                                        }
                                    },
                                    enabled = index < selectedSlots.lastIndex
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { selectedSlots.removeAt(index) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                item(key = "add_destinations_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Add Apps or Group Chats",
                            style = MaterialTheme.typography.titleSmall
                        )
                        OutlinedTextField(
                            value = customLabelInput,
                            onValueChange = { customLabelInput = it },
                            placeholder = { Text("Optional chat label (e.g. Family Chat)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text("Search apps…") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                items(filteredApps, key = { "pick_${it.uniqueKey}" }) { app ->
                    Surface(
                        onClick = {
                            val label = if (customLabelInput.isNotBlank()) {
                                "${app.appName} — ${customLabelInput.trim()}"
                            } else {
                                app.displayTitle()
                            }
                            selectedSlots.add(
                                DestinationSlot(
                                    label = label,
                                    packageName = app.packageName,
                                    activityName = app.activityName,
                                    appName = app.appName
                                )
                            )
                            customLabelInput = ""
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIconBadge(
                                packageName = app.packageName,
                                activityName = app.activityName,
                                appName = app.appName,
                                loadIcon = loadAppIcon,
                                size = 34.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = app.displayTitle(),
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = {
                                val label = if (customLabelInput.isNotBlank()) {
                                    "${app.appName} — ${customLabelInput.trim()}"
                                } else {
                                    app.displayTitle()
                                }
                                selectedSlots.add(
                                    DestinationSlot(
                                        label = label,
                                        packageName = app.packageName,
                                        activityName = app.activityName,
                                        appName = app.appName
                                    )
                                )
                                customLabelInput = ""
                            }) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("Add")
                            }
                        }
                    }
                }
            }
        }
    }
}
