package com.example.lifeos.ui.screens

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.CareTemplate
import com.example.lifeos.domain.InventoryBoxLabel
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.searchInventory
import com.example.lifeos.platform.attachment.InventoryQr
import kotlinx.coroutines.launch
import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.AssetDateKind
import com.example.lifeos.domain.model.AssetType
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.usecase.MaintenanceChange
import com.example.lifeos.ui.components.EmptyState
import java.time.LocalDate

@Composable
fun AssetsScreen(
    assets: List<Asset>,
    linkedTasksByAssetId: Map<Long, List<Task>>,
    onBack: () -> Unit,
    onUpsertAsset: (Asset) -> Unit,
    onArchiveAsset: (Long) -> Unit,
    onCreateMaintenanceReminder: (Long) -> Unit,
    onCreateBillReminder: (String, Long?) -> Unit,
    onOpenTask: (Task) -> Unit,
    modifier: Modifier = Modifier,
    initialRecordId: Long? = null,
    linkedNotes: (Long) -> List<Task> = { emptyList() },
    linkedAttachments: (Long) -> List<Attachment> = { emptyList() },
    onOpenNote: (Task) -> Unit = onOpenTask,
    onAddPhoto: (Long, Uri) -> Unit,
    onSetDate: (Long, AssetDateKind, LocalDate?, List<Int>, (Boolean) -> Unit) -> Unit,
    topicHistory: (@Composable (Long, (Task) -> Unit) -> Unit)? = null,
    onMaintenanceChange: (Long, MaintenanceChange, (Boolean) -> Unit) -> Unit,
    sharedLists: List<SharedList>,
    onCreateCareTasks: (Long, List<CareTemplate>, Long?, String, (Boolean) -> Unit) -> Unit,
) {
    var editing by remember { mutableStateOf<Asset?>(null) }
    var isAdding by remember { mutableStateOf(value = false) }
    var detailAssetId by rememberSaveable { mutableStateOf(initialRecordId) }
    var billForAssetId by remember { mutableStateOf<Long?>(null) }
    var showBillDialog by remember { mutableStateOf(value = false) }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedBoxId by rememberSaveable { mutableStateOf<String?>(null) }
    var exportBoxId by rememberSaveable { mutableStateOf<String?>(null) }
    var photoAssetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var statusRes by rememberSaveable { mutableStateOf<Int?>(null) }
    val resolver = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    val matches = assets.searchInventory(query, selectedBoxId)
    val locations = matches.groupBy { Triple(it.roomName, it.boxName, it.boxLabelId) }
        .entries.sortedWith(compareBy({ it.key.first.orEmpty() }, { it.key.second.orEmpty() }))

    val photos = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val id = photoAssetId
        photoAssetId = null
        if (uri != null && id != null) onAddPhoto(id, uri)
    }

    fun openBox(code: String?) {
        val id = code?.let(InventoryBoxLabel::idFrom)
        if (id == null || assets.searchInventory("", id).isEmpty()) {
            selectedBoxId = null
            statusRes = R.string.inventory_qr_missing
            return
        }
        query = ""
        selectedBoxId = id
        statusRes = null
    }

    val qrCamera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { image ->
        if (image != null) scope.launch { openBox(InventoryQr.readCameraPreview(image)) }
    }
    val qrImage = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch { openBox(InventoryQr.readImage(resolver, uri)) }
    }
    val qrPdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val id = exportBoxId
        exportBoxId = null
        if (uri != null && id != null) scope.launch {
            statusRes = if (InventoryQr.writePdf(resolver, uri, id)) {
                R.string.inventory_qr_saved
            } else {
                R.string.inventory_qr_save_failed
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.assets_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.navigate_back),
                        )
                    }
                },
                actions = {
                    TextButton(onClick = { showBillDialog = true }) {
                        Text(stringResource(R.string.asset_create_bill))
                    }
                    IconButton(onClick = { isAdding = true }) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.add_asset_cd),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        selectedBoxId = null
                        statusRes = null
                    },
                    label = { Text(stringResource(R.string.inventory_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow {
                    TextButton(onClick = {
                        try {
                            qrCamera.launch(null)
                        } catch (_: ActivityNotFoundException) {
                            statusRes = R.string.inventory_qr_camera_missing
                        }
                    }) {
                        Text(stringResource(R.string.inventory_qr_camera))
                    }
                    TextButton(onClick = { qrImage.launch(arrayOf("image/*")) }) {
                        Text(stringResource(R.string.inventory_qr_image))
                    }
                    if (selectedBoxId != null) {
                        TextButton(onClick = { selectedBoxId = null }) {
                            Text(stringResource(R.string.inventory_all))
                        }
                    }
                }
                statusRes?.let { Text(stringResource(it)) }
            }
            if (assets.isEmpty()) {
                item {
                    EmptyState(
                        title = stringResource(R.string.assets_empty),
                        subtitle = stringResource(R.string.assets_empty_hint),
                        icon = Icons.Outlined.Inventory2,
                    )
                }
            } else if (matches.isEmpty()) {
                item { Text(stringResource(R.string.inventory_no_results)) }
            }
            locations.forEach { (location, group) ->
                val (room, box, boxId) = location
                item {
                    Text(
                        text = listOfNotNull(room, box).joinToString(" / ")
                            .ifEmpty { stringResource(R.string.inventory_unplaced) },
                        style = MaterialTheme.typography.titleSmall,
                    )
                    if (boxId != null) {
                        TextButton(onClick = {
                            exportBoxId = boxId
                            qrPdf.launch("LifeOS-QR.pdf")
                        }) {
                            Text(stringResource(R.string.inventory_qr_pdf))
                        }
                    }
                }
                items(group, key = Asset::id) { asset ->
                    AssetRow(
                        asset = asset,
                        onClick = { detailAssetId = asset.id },
                        onEdit = { editing = asset },
                        onArchive = { onArchiveAsset(asset.id) },
                        onCreateMaintenance = { onCreateMaintenanceReminder(asset.id) },
                    ) {
                        billForAssetId = asset.id
                        showBillDialog = true
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (isAdding) {
        UpsertAssetDialog(
            initial = null,
            onDismiss = { isAdding = false },
        ) { draft ->
            onUpsertAsset(draft)
            isAdding = false
        }
    }
    editing?.let { asset ->
        UpsertAssetDialog(
            initial = asset,
            onDismiss = { editing = null },
        ) { draft ->
            onUpsertAsset(draft)
            editing = null
        }
    }
    detailAssetId?.let { assetId ->
        val asset = assets.find { it.id == assetId }
        if (asset != null) {
            val linked = linkedTasksByAssetId[assetId].orEmpty()
                .filter { !it.isArchived && !it.isCompleted }
            LinkedItemsDialog(
                title = asset.displayName,
                emptyLabel = stringResource(R.string.asset_linked_tasks_empty),
                tasks = linked,
                historyContent = {
                    asset.roomName?.let { Text(stringResource(R.string.inventory_room_value, it)) }
                    asset.boxName?.let { Text(stringResource(R.string.inventory_box_value, it)) }
                    asset.serialNumber?.let { Text(stringResource(R.string.inventory_serial_value, it)) }
                    AssetMaintenanceSection(asset = asset) { change, onResult ->
                        onMaintenanceChange(asset.id, change, onResult)
                    }
                    AssetCareSection(
                        asset = asset,
                        tasks = linkedTasksByAssetId[asset.id].orEmpty(),
                        sharedLists = sharedLists,
                    ) { templates, listId, newListName, onResult ->
                        onCreateCareTasks(asset.id, templates, listId, newListName, onResult)
                    }
                    AssetDatesSection(
                        asset = asset,
                        tasks = linkedTasksByAssetId[asset.id].orEmpty().filter { it.assetDateKind != null },
                        onSetDate = { kind, date, days, onResult ->
                            onSetDate(asset.id, kind, date, days, onResult)
                        },
                    )
                    TextButton(onClick = {
                        photoAssetId = asset.id
                        photos.launch(arrayOf("image/*"))
                    }) {
                        Text(stringResource(R.string.inventory_add_photo))
                    }
                    TextButton(onClick = {
                        photoAssetId = asset.id
                        photos.launch(arrayOf("application/pdf", "image/*"))
                    }) {
                        Text(stringResource(R.string.asset_add_document))
                    }
                    topicHistory?.invoke(asset.id) {
                        detailAssetId = null
                        onOpenNote(it)
                    }
                },
                notes = linkedNotes(asset.id),
                attachments = linkedAttachments(asset.id),
                onOpenNote = {
                    detailAssetId = null
                    onOpenNote(it)
                },
                onDismiss = {
                    if (initialRecordId != null) onBack() else detailAssetId = null
                },
                onOpenTask = {
                    detailAssetId = null
                    onOpenTask(it)
                },
                sectionLabelRes = R.string.asset_linked_tasks,
            )
        }
    }

    if (showBillDialog) {
        BillReminderDialog(
            onDismiss = {
                showBillDialog = false
                billForAssetId = null
            },
        ) { title ->
            onCreateBillReminder(title, billForAssetId)
            showBillDialog = false
            billForAssetId = null
        }
    }
}

@Composable
private fun AssetRow(
    asset: Asset,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onCreateMaintenance: () -> Unit,
    onCreateBill: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = asset.displayName,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = assetTypeLabel(asset.assetType),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    asset.nextMaintenanceAt?.let { next ->
                        Text(
                            text = next.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.edit),
                    )
                }
                IconButton(onClick = onArchive) {
                    Icon(
                        imageVector = Icons.Default.Archive,
                        contentDescription = stringResource(R.string.asset_archive),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onCreateMaintenance) {
                    Text(stringResource(R.string.asset_create_maintenance))
                }
                TextButton(onClick = onCreateBill) {
                    Text(stringResource(R.string.asset_create_bill))
                }
            }
        }
    }
}

@Composable
private fun BillReminderDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.asset_create_bill)) },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(stringResource(R.string.bill_title_label)) },
                placeholder = { Text(stringResource(R.string.bill_title_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title) },
                enabled = title.isNotBlank(),
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun UpsertAssetDialog(
    initial: Asset?,
    onDismiss: () -> Unit,
    onConfirm: (Asset) -> Unit,
) {
    var name by remember(initial?.id) { mutableStateOf(initial?.displayName.orEmpty()) }
    var assetType by remember(initial?.id) {
        mutableStateOf(initial?.assetType ?: AssetType.OTHER)
    }
    var notes by remember(initial?.id) { mutableStateOf(initial?.notes.orEmpty()) }
    var room by rememberSaveable(initial?.id) { mutableStateOf(initial?.roomName.orEmpty()) }
    var box by rememberSaveable(initial?.id) { mutableStateOf(initial?.boxName.orEmpty()) }
    var serial by rememberSaveable(initial?.id) { mutableStateOf(initial?.serialNumber.orEmpty()) }
    var nextMaintenance by remember(initial?.id) {
        mutableStateOf(initial?.nextMaintenanceAt?.toString().orEmpty())
    }
    var purchaseDate by rememberSaveable(initial?.id) { mutableStateOf(initial?.purchaseDate) }
    var purchasePicker by rememberSaveable(initial?.id) { mutableStateOf(false) }
    var everyDays by remember(initial?.id) {
        mutableStateOf(initial?.maintenanceEveryDays?.toString().orEmpty())
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (initial == null) R.string.add_asset_title else R.string.edit_asset_title,
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.asset_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text(stringResource(R.string.inventory_room)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = box,
                    onValueChange = { box = it },
                    label = { Text(stringResource(R.string.inventory_box)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = serial,
                    onValueChange = { serial = it },
                    label = { Text(stringResource(R.string.inventory_serial)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(R.string.asset_type_label),
                    style = MaterialTheme.typography.labelLarge,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AssetType.entries.toList(), key = { it.name }) { type ->
                        FilterChip(
                            selected = assetType == type,
                            onClick = { assetType = type },
                            label = { Text(assetTypeLabel(type)) },
                        )
                    }
                }
                FlowRow {
                    TextButton(onClick = { purchasePicker = true }) {
                        Text(
                            purchaseDate?.let { stringResource(R.string.asset_purchase_date_value, it.toString()) }
                                ?: stringResource(R.string.asset_purchase_date_pick),
                        )
                    }
                    if (purchaseDate != null) {
                        TextButton(onClick = { purchaseDate = null }) {
                            Text(stringResource(R.string.asset_purchase_date_clear))
                        }
                    }
                }
                OutlinedTextField(
                    value = nextMaintenance,
                    onValueChange = { nextMaintenance = it },
                    label = { Text(stringResource(R.string.asset_next_maintenance_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = everyDays,
                    onValueChange = { everyDays = it.filter(Char::isDigit).take(4) },
                    label = { Text(stringResource(R.string.asset_maintenance_every_days_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.asset_notes_label)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) return@Button
                    val parsedDate = nextMaintenance.trim()
                        .takeIf { it.isNotEmpty() }
                        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                    onConfirm(
                        (initial ?: Asset(displayName = trimmed)).copy(
                            displayName = trimmed,
                            assetType = assetType,
                            roomName = room,
                            boxName = box,
                            serialNumber = serial,
                            notes = notes.trim().takeIf { it.isNotEmpty() },
                            nextMaintenanceAt = parsedDate,
                            purchaseDate = purchaseDate,
                            maintenanceEveryDays = everyDays.toIntOrNull()?.takeIf { it > 0 },
                        ),
                    )
                },
                enabled = name.isNotBlank(),
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
    if (purchasePicker) {
        PlanAvailabilityDatePicker(
            date = purchaseDate ?: LocalDate.now(),
            onDateChange = {
                purchaseDate = it
                purchasePicker = false
            },
            onClose = { purchasePicker = false },
        )
    }
}

@Composable
private fun assetTypeLabel(type: AssetType): String = stringResource(
    when (type) {
        AssetType.VEHICLE -> R.string.asset_type_vehicle
        AssetType.PET -> R.string.asset_type_pet
        AssetType.PLANT -> R.string.asset_type_plant
        AssetType.HOME -> R.string.asset_type_home
        AssetType.OTHER -> R.string.asset_type_other
    },
)
