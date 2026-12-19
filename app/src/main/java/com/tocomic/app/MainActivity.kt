package com.tocomic.app

import android.app.Activity
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Parcelable
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentEnforcement
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.tocomic.app.data.ActivityMeta
import com.tocomic.app.data.AppMessagesApi
import com.tocomic.app.data.AppPrefs
import com.tocomic.app.data.CloudFailure
import com.tocomic.app.data.CloudSyncException
import com.tocomic.app.data.CloudSyncManager
import com.tocomic.app.data.CloudSyncStore
import com.tocomic.app.data.CppImport
import com.tocomic.app.data.RemoteActivity
import com.tocomic.app.data.SnapshotCodec
import com.tocomic.app.data.TripStore
import com.tocomic.app.data.ProjectData
import com.tocomic.app.data.ProjectStore
import com.tocomic.app.data.SuggestionApi
import com.tocomic.app.data.SuggestionStore
import com.tocomic.app.data.UpdateInstaller
import com.tocomic.app.data.VenueMapStore
import com.tocomic.app.data.VenueMapState
import com.tocomic.app.model.AppNotice
import com.tocomic.app.model.AppUpdate
import com.tocomic.app.model.Booth
import com.tocomic.app.model.BoothState
import com.tocomic.app.model.BoothUi
import com.tocomic.app.model.CloudLink
import com.tocomic.app.model.CloudRole
import com.tocomic.app.model.CloudState
import com.tocomic.app.model.CustomBooth
import com.tocomic.app.model.TripProject
import com.tocomic.app.model.Hall
import com.tocomic.app.model.HallMeta
import com.tocomic.app.model.ProjectSpec
import com.tocomic.app.model.TripSnapshot
import com.tocomic.app.model.TripTab
import com.tocomic.app.model.ProjectOverrides
import com.tocomic.app.model.SortMode
import com.tocomic.app.model.Suggestion
import com.tocomic.app.ui.ToComicTheme
import com.tocomic.app.ui.AppPalette
import com.tocomic.app.ui.CodeFont
import com.tocomic.app.ui.FavoriteRed
import com.tocomic.app.ui.VenueMapScreen
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class FileMode { Export, Import }

// 「提交建议 / 我的建议」两个入口暂时关闭（只是隐藏设置页的两行，弹窗、接口、服务端都还在）。
// 要重新开放，把这里改回 true 即可。
private const val SUGGESTION_ENTRY_ENABLED = false

private enum class ImportConflict { KeepExisting, OverwriteWithNotes, OverwriteWithoutNotes }

class MainActivity : ComponentActivity() {
    // 由 ACTION_SEND / ACTION_VIEW 送进来的行程文件；导入后置空
    private val incomingShare = mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) incomingShare.value = extractSharedUri(intent)
        setContent {
            val prefs = remember { AppPrefs(applicationContext) }
            var paletteKey by remember { mutableStateOf(prefs.themePalette) }
            ToComicTheme(palette = AppPalette.byKey(paletteKey)) {
                AppRoot(
                    incomingShare = incomingShare,
                    paletteKey = paletteKey,
                    onPaletteChange = { key ->
                        paletteKey = key
                        prefs.themePalette = key
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractSharedUri(intent)?.let { incomingShare.value = it }
    }
}

private fun extractSharedUri(intent: Intent?): Uri? {
    if (intent == null) return null
    return when (intent.action) {
        Intent.ACTION_SEND -> {
            // 先按 Parcelable 取再安全转换：个别应用会把 EXTRA_STREAM 塞成别的类型，
            // 直接写 <Uri> 泛型会在运行期抛 ClassCastException。
            @Suppress("DEPRECATION")
            val stream = intent.getParcelableExtra<Parcelable>(Intent.EXTRA_STREAM)
            (stream as? Uri) ?: intent.data
        }
        Intent.ACTION_VIEW -> intent.data
        else -> null
    }
}

@Composable
private fun AppRoot(
    incomingShare: MutableState<Uri?>,
    paletteKey: String,
    onPaletteChange: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val projectStore = remember { ProjectStore(context) }
    val customProjects = remember { mutableStateListOf<TripProject>() }
    val deletedBuiltInIds = remember { mutableStateListOf<String>() }
    val builtInOverrides = remember { mutableStateMapOf<String, ProjectOverrides>() }
    var selectedProjectId by remember { mutableStateOf<String?>(null) }
    var showAddProject by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var projectMenuId by remember { mutableStateOf<String?>(null) }
    var editingProject by remember { mutableStateOf<TripProject?>(null) }
    var deletingProject by remember { mutableStateOf<TripProject?>(null) }
    val appPrefs = remember { AppPrefs(context) }
    var pendingNotices by remember { mutableStateOf<List<AppNotice>>(emptyList()) }
    var updateInfo by remember { mutableStateOf<AppUpdate?>(null) }
    var updating by remember { mutableStateOf(false) }
    var showDeclaration by remember { mutableStateOf(!appPrefs.declarationAccepted) }

    val cloudStore = remember { CloudSyncStore(context) }
    val cloudIdentity = remember { SuggestionStore(context) }
    var cloudLinks by remember { mutableStateOf(cloudStore.loadLinks()) }
    var showJoinActivity by remember { mutableStateOf(false) }
    var viewingActivityId by remember { mutableStateOf<String?>(null) }

    fun cloudErrorText(error: Throwable?): String = when ((error as? CloudSyncException)?.failure) {
        CloudFailure.QuotaExceeded -> "云端空间不足（每台设备限 50MB）"
        CloudFailure.TooLarge -> "活动内容过大，无法上传"
        CloudFailure.ShareEnded -> "分享已取消"
        CloudFailure.NotOwner -> "只有分享者可以取消分享"
        CloudFailure.NotFound -> "活动ID 不存在"
        CloudFailure.Unauthorized -> "身份校验失败，请稍后重试"
        CloudFailure.Conflict -> "同步冲突，请稍后重试"
        else -> "操作失败，请检查网络"
    }

    // 主页导入完整项目：文件里带项目名就用它新建一个项目；项目 id 与已有项目冲突时不复用。
    // 必须注册在下面的声明弹窗提前 return 之前，否则 Composable 调用顺序会变。
    val projectImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val loaded = runCatching { TripStore(context, "__project_import__").importFrom(uri) }
            val snapshot = loaded.getOrNull()
            if (snapshot == null) {
                Toast.makeText(context, "导入失败: 无法解析文件", Toast.LENGTH_LONG).show()
                return@launch
            }
            val spec = snapshot.project
            val title = spec?.title?.takeIf { it.isNotBlank() } ?: "导入的项目"
            val takenIds = ProjectData.projects.map { it.id }.toSet() + customProjects.map { it.id }.toSet()
            val newId = spec?.id?.takeIf { it.isNotBlank() && it !in takenIds }
                ?: "custom-${System.currentTimeMillis()}"
            customProjects.add(
                TripProject(
                    id = newId,
                    title = title,
                    subtitle = spec?.subtitle.orEmpty(),
                    year = spec?.year.orEmpty(),
                    note = spec?.note.orEmpty(),
                    halls = emptyList(),
                    booths = emptyList()
                )
            )
            projectStore.saveProjects(
                customProjects.toList(),
                deletedBuiltInIds.toSet(),
                builtInOverrides.toMap()
            )
            // 内置展台转成自定义展台，否则新项目里看不到任何展台
            TripStore(context, newId).saveSnapshotCommitted(SnapshotCodec.asCustomProject(snapshot))
            Toast.makeText(context, "已导入项目「$title」", Toast.LENGTH_LONG).show()
        }
    }

    if (showDeclaration) {
        DeclarationDialog(
            onDecline = {
                val activity = context as? Activity
                activity?.finishAffinity()
                activity?.finish()
            },
            onAccept = {
                appPrefs.declarationAccepted = true
                showDeclaration = false
            }
        )
        return
    }

    val allProjects = remember(
        customProjects.toList(),
        deletedBuiltInIds.toSet(),
        builtInOverrides.toMap()
    ) {
        ProjectData.projects
            .filter { it.id !in deletedBuiltInIds }
            .map { builtIn ->
                val override = builtInOverrides[builtIn.id]
                if (override == null) {
                    builtIn
                } else {
                    builtIn.copy(
                        title = override.title,
                        subtitle = override.subtitle,
                        year = override.year,
                        note = override.note
                    )
                }
            } + customProjects
    }
    val project = selectedProjectId?.let { id -> allProjects.firstOrNull { it.id == id } }
    val menuProject = projectMenuId?.let { id -> allProjects.firstOrNull { it.id == id } }

    fun persistProjects() {
        projectStore.saveProjects(
            customProjects.toList(),
            deletedBuiltInIds.toSet(),
            builtInOverrides.toMap()
        )
    }

    LaunchedEffect(Unit) {
        val state = projectStore.loadProjectState()
        customProjects.addAll(state.customProjects)
        deletedBuiltInIds.addAll(state.deletedBuiltInIds)
        builtInOverrides.putAll(state.overrides)
    }

    LaunchedEffect(Unit) {
        val messages = AppMessagesApi.fetch().getOrNull() ?: return@LaunchedEffect
        val seen = appPrefs.seenNoticeIds()
        pendingNotices = messages.notices.filter { it.id !in seen }
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        val currentVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            packageInfo.longVersionCode.toInt()
        } else {
            @Suppress("DEPRECATION")
            packageInfo.versionCode
        }
        updateInfo = messages.update?.takeIf { it.versionCode > currentVersionCode }
    }

    // 收到外部分享来的行程文件：只有一个项目时直接进去，否则提示先打开项目。
    // 多项目时不丢弃这份分享，等用户打开任意项目后再导入。
    val sharedUri = incomingShare.value
    LaunchedEffect(sharedUri, allProjects.size) {
        if (sharedUri == null || selectedProjectId != null) return@LaunchedEffect
        if (allProjects.size == 1) {
            selectedProjectId = allProjects.first().id
        } else {
            Toast.makeText(context, "收到分享文件, 请先打开要导入的项目", Toast.LENGTH_LONG).show()
        }
    }

    BackHandler(enabled = showSettings || project != null) {
        if (showSettings) showSettings = false else selectedProjectId = null
    }

    if (showSettings) {
        SettingsScreen(
            onBack = { showSettings = false },
            paletteKey = paletteKey,
            onPaletteChange = onPaletteChange
        )
    } else if (project == null) {
        ProjectHome(
            projects = allProjects,
            cloudLinks = cloudLinks,
            onOpen = { selectedProjectId = it },
            onLongPress = { projectMenuId = it },
            onAddProject = { showAddProject = true },
            onImportProject = { projectImportLauncher.launch(arrayOf("*/*")) },
            onSettings = { showSettings = true }
        )
    } else {
        TripAppScreen(
            project = project,
            onBack = {
                selectedProjectId = null
                cloudLinks = cloudStore.loadLinks()
            },
            sharedUri = sharedUri,
            onSharedUriConsumed = { incomingShare.value = null },
            onRemoteMeta = { meta ->
                if (ProjectData.projects.any { it.id == project.id }) {
                    builtInOverrides[project.id] =
                        ProjectOverrides(meta.title, meta.subtitle, meta.year, meta.note)
                } else {
                    val index = customProjects.indexOfFirst { it.id == project.id }
                    if (index >= 0) {
                        customProjects[index] = customProjects[index].copy(
                            title = meta.title,
                            subtitle = meta.subtitle,
                            year = meta.year,
                            note = meta.note
                        )
                    }
                }
                persistProjects()
                cloudLinks = cloudStore.loadLinks()
            }
        )
    }

    if (showAddProject) {
        AddProjectDialog(
            normalize = { TripStore.normalizePunctuation(it) },
            onDismiss = { showAddProject = false },
            onJoin = {
                showAddProject = false
                showJoinActivity = true
            },
            onSave = { title, year, subtitle, note ->
                val newProject = TripProject(
                    id = "custom-${System.currentTimeMillis()}",
                    title = title,
                    subtitle = subtitle,
                    year = year,
                    note = note,
                    halls = emptyList(),
                    booths = emptyList()
                )
                customProjects.add(newProject)
                persistProjects()
                showAddProject = false
                selectedProjectId = newProject.id
            }
        )
    }

    editingProject?.let { target ->
        AddProjectDialog(
            initial = target,
            normalize = { TripStore.normalizePunctuation(it) },
            onDismiss = { editingProject = null },
            onJoin = {},
            onSave = { title, year, subtitle, note ->
                if (ProjectData.projects.any { it.id == target.id }) {
                    builtInOverrides[target.id] = ProjectOverrides(
                        title = title,
                        subtitle = subtitle,
                        year = year,
                        note = note
                    )
                } else {
                    val index = customProjects.indexOfFirst { it.id == target.id }
                    if (index >= 0) {
                        customProjects[index] = customProjects[index].copy(
                            title = title,
                            subtitle = subtitle,
                            year = year,
                            note = note
                        )
                    }
                }
                persistProjects()
                editingProject = null
            }
        )
    }

    if (menuProject != null) {
        val target = menuProject
        val link = cloudLinks[target.id]
        ProjectActionsDialog(
            project = target,
            cloudLink = link,
            onImportMap = {
                projectMenuId = null
                val mapStore = VenueMapStore(context, target.id)
                val current = mapStore.load()
                if (!current.imported) mapStore.save(current.copy(imported = true))
                Toast.makeText(context, "已为「${target.title}」导入场馆地图", Toast.LENGTH_SHORT).show()
            },
            onEdit = {
                projectMenuId = null
                editingProject = target
            },
            onDelete = {
                projectMenuId = null
                deletingProject = target
            },
            onUpload = {
                projectMenuId = null
                scope.launch {
                    val store = TripStore(context, target.id)
                    // 内置项目的展台放在 ProjectData 里，快照里没有，上传时补进去
                    val snapshot = store.loadSnapshot().let { loaded ->
                        if (loaded.booths.isEmpty()) loaded.copy(booths = target.booths) else loaded
                    }
                    val meta = ActivityMeta(target.title, target.subtitle, target.year, target.note)
                    CloudSyncManager.upload(cloudIdentity, cloudStore, target.id, meta, store.snapshotJson(snapshot))
                        .onSuccess { activityId ->
                            cloudLinks = cloudStore.loadLinks()
                            Toast.makeText(context, "已上传云端，活动ID $activityId", Toast.LENGTH_LONG).show()
                        }
                        .onFailure { error ->
                            Toast.makeText(context, cloudErrorText(error), Toast.LENGTH_LONG).show()
                        }
                }
            },
            onViewActivityId = {
                projectMenuId = null
                viewingActivityId = link?.activityId
            },
            onCancelSync = {
                projectMenuId = null
                scope.launch {
                    CloudSyncManager.leave(cloudIdentity, cloudStore, target.id)
                    cloudLinks = cloudStore.loadLinks()
                    Toast.makeText(context, "已取消同步，内容保留在本地", Toast.LENGTH_LONG).show()
                }
            },
            onUnshare = {
                projectMenuId = null
                scope.launch {
                    CloudSyncManager.unshare(cloudIdentity, cloudStore, target.id)
                        .onSuccess {
                            cloudLinks = cloudStore.loadLinks()
                            Toast.makeText(context, "已取消分享，其他成员将各自保留本地副本", Toast.LENGTH_LONG).show()
                        }
                        .onFailure { error ->
                            Toast.makeText(context, cloudErrorText(error), Toast.LENGTH_LONG).show()
                        }
                }
            },
            onDismiss = { projectMenuId = null }
        )
    }

    if (showJoinActivity) {
        JoinActivityDialog(
            onDismiss = { showJoinActivity = false },
            onJoin = { activityId ->
                scope.launch {
                    val projectId = "custom-${System.currentTimeMillis()}"
                    val result = CloudSyncManager.join(cloudIdentity, cloudStore, projectId, activityId)
                    val remote = result.getOrNull()
                    if (remote == null) {
                        showJoinActivity = false
                        Toast.makeText(context, cloudErrorText(result.exceptionOrNull()), Toast.LENGTH_LONG).show()
                        return@launch
                    }
                    val snapshot = runCatching { SnapshotCodec.decode(remote.snapshot) }.getOrNull() ?: TripSnapshot()
                    customProjects.add(
                        TripProject(
                            id = projectId,
                            title = remote.title.ifBlank { "云端活动" },
                            subtitle = remote.subtitle,
                            year = remote.year,
                            note = remote.note,
                            halls = emptyList(),
                            booths = emptyList()
                        )
                    )
                    persistProjects()
                    TripStore(context, projectId).saveSnapshotCommitted(SnapshotCodec.asCustomProject(snapshot))
                    cloudLinks = cloudStore.loadLinks()
                    showJoinActivity = false
                    Toast.makeText(context, "已加入活动 $activityId", Toast.LENGTH_LONG).show()
                }
            }
        )
    }

    viewingActivityId?.let { activityId ->
        MessageDialog(
            title = "活动ID",
            body = activityId,
            confirmLabel = "知道了",
            onConfirm = { viewingActivityId = null }
        )
    }

    deletingProject?.let { target ->
        DeleteProjectConfirm(
            project = target,
            onDismiss = { deletingProject = null },
            onConfirm = {
                VenueMapStore(context, target.id).clear()
                if (ProjectData.projects.any { it.id == target.id }) {
                    if (target.id !in deletedBuiltInIds) deletedBuiltInIds.add(target.id)
                } else {
                    val index = customProjects.indexOfFirst { it.id == target.id }
                    if (index >= 0) customProjects.removeAt(index)
                    TripStore(context, target.id).clear()
                }
                persistProjects()
                deletingProject = null
            }
        )
    }

    pendingNotices.firstOrNull()?.let { notice ->
        MessageDialog(
            title = notice.title,
            body = notice.body,
            confirmLabel = "确定",
            onConfirm = {
                appPrefs.markNoticeSeen(notice.id)
                pendingNotices = pendingNotices.drop(1)
            }
        )
    }

    updateInfo?.let { update ->
        MessageDialog(
            title = update.title.ifBlank { "发现新版本 ${update.versionName}" },
            body = update.body.ifBlank { "发现新版本 ${update.versionName}, 是否立即更新?" },
            confirmLabel = "更新",
            dismissLabel = "取消",
            onDismiss = { updateInfo = null },
            onConfirm = {
                val url = update.url.takeIf {
                    it.isNotBlank() && it.startsWith("https://")
                } ?: return@MessageDialog
                if (updating) return@MessageDialog
                if (!UpdateInstaller.canInstall(context)) {
                    UpdateInstaller.openInstallPermissionSettings(context)
                    return@MessageDialog
                }
                updating = true
                scope.launch {
                    try {
                        Toast.makeText(context, "正在下载更新...", Toast.LENGTH_SHORT).show()
                        val apk = UpdateInstaller.download(context, url).getOrElse {
                            Toast.makeText(context, "更新下载失败, 请稍后重试", Toast.LENGTH_SHORT).show()
                            return@launch
                        }
                        if (!UpdateInstaller.verifySignature(context, apk)) {
                            apk.delete()
                            Toast.makeText(context, "更新包签名校验失败, 已取消安装", Toast.LENGTH_SHORT).show()
                            return@launch
                        }
                        if (!UpdateInstaller.install(context, apk)) {
                            apk.delete()
                            Toast.makeText(context, "无法安装更新, 请稍后重试", Toast.LENGTH_SHORT).show()
                            return@launch
                        }
                        updateInfo = null
                    } finally {
                        updating = false
                    }
                }
            }
        )
    }
}

@Composable
private fun ProjectHome(
    projects: List<TripProject>,
    cloudLinks: Map<String, CloudLink>,
    onOpen: (String) -> Unit,
    onLongPress: (String) -> Unit,
    onAddProject: () -> Unit,
    onImportProject: () -> Unit,
    onSettings: () -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "展会项目",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onImportProject, modifier = Modifier.pressScale()) {
                        Icon(painterResource(R.drawable.ic_import), contentDescription = "导入完整项目")
                    }
                    IconButton(onClick = onAddProject, modifier = Modifier.pressScale()) {
                        Icon(painterResource(R.drawable.ic_add), contentDescription = "添加项目")
                    }
                    IconButton(onClick = onSettings, modifier = Modifier.pressScale()) {
                        Icon(painterResource(R.drawable.ic_settings), contentDescription = "设置")
                    }
                }
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(projects, key = { it.id }) { project ->
                    ProjectCard(
                        project = project,
                        cloudState = CloudSyncManager.statusOf(cloudLinks[project.id]),
                        onClick = { onOpen(project.id) },
                        onLongClick = { onLongPress(project.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    onBack: () -> Unit,
    paletteKey: String,
    onPaletteChange: (String) -> Unit
) {
    val context = LocalContext.current
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrDefault("0.0.2")
    }
    val versionCode = remember {
        runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode
            else @Suppress("DEPRECATION") info.versionCode.toLong()
        }.getOrDefault(0L)
    }
    val snackbar = remember { SnackbarHostState() }
    val suggestionStore = remember { SuggestionStore(context) }
    val clientId = remember { suggestionStore.clientId() }
    var showSuggestion by remember { mutableStateOf(false) }
    var showMySuggestions by remember { mutableStateOf(false) }
    var showImportSettings by remember { mutableStateOf(false) }

    if (showMySuggestions) {
        MySuggestionsScreen(onBack = { showMySuggestions = false })
        return
    }
    if (showImportSettings) {
        ImportSettingsScreen(onBack = { showImportSettings = false })
        return
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.pressScale()) {
                        Icon(painterResource(R.drawable.ic_back), contentDescription = "返回")
                    }
                    Text(
                        text = "设置",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "应用版本", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "V$versionName（$versionCode）",
                            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = CodeFont),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                // 配色三选一：暖橙（默认）/ 苔笺（绿）/ 靛笺（靛蓝）
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(text = "配色", style = MaterialTheme.typography.bodyLarge)
                        AppPalette.entries.forEach { palette ->
                            val selected = palette.key == paletteKey
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onPaletteChange(palette.key) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(palette.swatch)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (selected) "${palette.label} · 当前" else palette.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                    Text(
                                        text = palette.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        painterResource(R.drawable.ic_check),
                                        contentDescription = "当前配色",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        Text(
                            text = "深浅跟随系统；改完立即生效，默认保持暖橙。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                // 「提交建议 / 我的建议」两个入口暂时关闭（SUGGESTION_ENTRY_ENABLED = false）
                if (SUGGESTION_ENTRY_ENABLED) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressScale()
                        .clickable { showSuggestion = true },
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "提交建议", style = MaterialTheme.typography.bodyLarge)
                        Icon(
                            painterResource(R.drawable.ic_chevron_right),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressScale()
                        .clickable { showMySuggestions = true },
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "我的建议", style = MaterialTheme.typography.bodyLarge)
                        Icon(
                            painterResource(R.drawable.ic_chevron_right),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressScale()
                        .clickable { showImportSettings = true },
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "导入设置", style = MaterialTheme.typography.bodyLarge)
                        Icon(
                            painterResource(R.drawable.ic_chevron_right),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        CreditRow(
                            name = "phdetectar",
                            intro = "主要开发",
                            imageRes = R.drawable.me
                        )
                        CreditRow(
                            name = "deepseek",
                            intro = "主要开发",
                            imageRes = R.drawable.deepseek
                        )
                        CreditRow(
                            name = "opus5",
                            intro = "安全和钱包最严厉的父亲",
                            imageRes = R.drawable.claude
                        )
                    }
                }
            }
            SnackbarHost(
                hostState = snackbar,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            )
        }
    }

    if (showSuggestion) {
        SuggestionDialog(
            appVersion = versionName,
            normalize = { TripStore.normalizePunctuation(it) },
            onDismiss = { showSuggestion = false },
            onSubmit = { title, content ->
                val result = SuggestionApi.submit(
                    clientId = clientId,
                    title = title,
                    content = content,
                    appVersion = versionName,
                    deviceModel = Build.MODEL,
                    androidVersion = Build.VERSION.RELEASE
                )
                if (result.isSuccess) {
                    result.getOrNull()?.takeIf { it.isNotBlank() }?.let { suggestionStore.saveClientSecret(it) }
                    snackbar.showSnackbar("建议已提交")
                } else {
                    snackbar.showSnackbar("提交失败, 请检查网络后重试")
                }
                result.isSuccess
            }
        )
    }
}

@Composable
private fun MySuggestionsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val suggestionStore = remember { SuggestionStore(context) }
    var identity by remember { mutableStateOf(suggestionStore.clientId() to suggestionStore.clientSecret()) }
    val clientId = identity.first
    val clientSecret = identity.second
    var suggestions by remember { mutableStateOf<List<Suggestion>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var loadFailed by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableStateOf(0) }

    LaunchedEffect(clientId, clientSecret, refreshKey) {
        loading = true
        loadFailed = false
        SuggestionApi.list(clientId, clientSecret)
            .onSuccess { suggestions = it }
            .onFailure { loadFailed = true }
        loading = false
    }

    BackHandler(enabled = true) { onBack() }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.pressScale()) {
                    Icon(painterResource(R.drawable.ic_back), contentDescription = "返回")
                }
                Text(
                    text = "我的建议",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            when {
                loading -> Text(
                    text = "加载中...",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                loadFailed -> Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (clientSecret.isBlank()) "身份凭证已丢失, 历史建议无法读取" else "加载失败, 身份凭证可能已失效",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { refreshKey += 1 }) {
                                Text("重试")
                            }
                            Button(
                                onClick = {
                                    identity = suggestionStore.resetIdentity() to ""
                                    refreshKey += 1
                                }
                            ) {
                                Text("重置身份")
                            }
                        }
                    }
                }
                suggestions.isEmpty() -> Text(
                    text = "暂无建议",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(suggestions, key = { it.id }) { suggestion ->
                        SuggestionCard(suggestion)
                    }


                }
            }
        }
    }
}

private suspend fun saveExportToDownloads(context: Context, projectId: String, json: String): Boolean =
    withContext(Dispatchers.IO) {
        runCatching {
            val name = "toComic-$projectId-${System.currentTimeMillis()}.json"
            val bytes = json.toByteArray(Charsets.UTF_8)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, name)
                    put(MediaStore.Downloads.MIME_TYPE, "application/json")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("insert failed")
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                    ?: error("open failed")
            } else {
                @Suppress("DEPRECATION")
                val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                dir.mkdirs()
                File(dir, name).writeBytes(bytes)
            }
        }.isSuccess
    }

// 分享走系统分享面板。MIME 用 */* 而不是 application/json：
// 声明接收 application/json 的应用极少，用严格类型会让分享面板几乎是空的，
// 表现出来就是「点了分享没反应」。文件本身仍是 .json，接收方靠 Uri 的 MIME 与后缀识别。
private const val EXPORT_SHARE_MIME = "*/*"

private suspend fun shareExportFile(context: Context, projectId: String, json: String): Boolean {
    val uri = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "exports")
            dir.mkdirs()
            val file = File(dir, "toComic-$projectId-${System.currentTimeMillis()}.json")
            file.writeText(json)
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull()
    } ?: return false

    return withContext(Dispatchers.Main) {
        runCatching {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = EXPORT_SHARE_MIME
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TITLE, "toComic 行程数据")
                clipData = ClipData.newRawUri("toComic 行程数据", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(send, "分享项目数据").apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
        }.isSuccess
    }
}

@Composable
private fun ImportSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val appPrefs = remember { AppPrefs(context) }
    var selectedMode by remember { mutableStateOf(appPrefs.importConflictMode) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.pressScale()) {
                    Icon(painterResource(R.drawable.ic_back), contentDescription = "返回")
                }
                Text(
                    text = "导入设置",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            ImportConflictOption("保留已有数据", selectedMode == "keep") {
                selectedMode = "keep"
                appPrefs.importConflictMode = "keep"
            }
            ImportConflictOption("覆盖已有数据(含备注)", selectedMode == "overwrite_notes") {
                selectedMode = "overwrite_notes"
                appPrefs.importConflictMode = "overwrite_notes"
            }
            ImportConflictOption("覆盖已有数据(不含备注)", selectedMode == "overwrite_no_notes") {
                selectedMode = "overwrite_no_notes"
                appPrefs.importConflictMode = "overwrite_no_notes"
            }
            ImportConflictOption("每次询问", selectedMode == null) {
                selectedMode = null
                appPrefs.importConflictMode = null
            }
        }
    }
}

@Composable
private fun CreditRow(name: String, intro: String, imageRes: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Image(
            painter = painterResource(imageRes),
            contentDescription = name,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape),
            contentScale = ContentScale.Crop
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = intro,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ImportConflictOption(label: String, selected: Boolean, onSelect: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale()
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontWeight = FontWeight.SemiBold)
            if (selected) {
                Icon(
                    painterResource(R.drawable.ic_sort_done),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun SuggestionCard(suggestion: Suggestion) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = suggestion.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = suggestion.content,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = formatSuggestionTime(suggestion.submittedAt),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = CodeFont),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (suggestion.reply.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "开发者回复",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = suggestion.reply,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

private fun formatSuggestionTime(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    return runCatching {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(timestamp))
    }.getOrDefault("")
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SuggestionDialog(
    appVersion: String,
    normalize: (String) -> String,
    onDismiss: () -> Unit,
    onSubmit: suspend (title: String, content: String) -> Boolean
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    val cleanTitle = normalize(title).trim()
    val cleanContent = normalize(content).trim()
    val canSubmit = cleanTitle.isNotBlank() && cleanContent.isNotBlank() && !submitting
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "提交建议",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "V$appVersion",
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = CodeFont),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = normalize(sanitizeLength(it, 200)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                label = { Text("标题") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
            )
            OutlinedTextField(
                value = content,
                onValueChange = { content = normalize(sanitizeLength(it, 5000)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                shape = RoundedCornerShape(18.dp),
                label = { Text("内容") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() }
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss, enabled = !submitting) { Text("取消") }
                TextButton(
                    enabled = canSubmit,
                    onClick = {
                        scope.launch {
                            submitting = true
                            val success = onSubmit(cleanTitle, cleanContent)
                            submitting = false
                            if (success) onDismiss()
                        }
                    }
                ) {
                    Text(if (submitting) "提交中..." else "提交")
                }
            }
        }
    }
}



@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StatusChip(text: String, color: Color) {
    Box(
        modifier = Modifier
            .height(24.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ProjectCard(
    project: TripProject,
    cloudState: CloudState,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .pressScale()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Capsule(text = project.year, color = MaterialTheme.colorScheme.primary)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = project.subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusChip(
                text = if (cloudState == CloudState.Syncing) "云端" else "本地",
                color = if (cloudState == CloudState.Syncing) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Icon(
                painterResource(R.drawable.ic_chevron_right),
                contentDescription = "进入项目",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MessageDialog(
    title: String,
    body: String,
    confirmLabel: String,
    dismissLabel: String? = null,
    onDismiss: (() -> Unit)? = null,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = { if (dismissLabel != null) onDismiss?.invoke() }) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (dismissLabel != null && onDismiss != null) {
                        TextButton(onClick = onDismiss, modifier = Modifier.pressScale()) {
                            Text(dismissLabel)
                        }
                    }
                    TextButton(onClick = onConfirm, modifier = Modifier.pressScale()) {
                        Text(confirmLabel, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun DeclarationDialog(onDecline: () -> Unit, onAccept: () -> Unit) {
    Dialog(onDismissRequest = {}) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "声明",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "本应用正处于测试阶段, 尚有很多不完美的地方, 欢迎您的反馈\n提交建议时会发送建议内容, 应用版本与设备型号; 服务器仅保存 IP 的哈希值用于限流与安全审计",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDecline, modifier = Modifier.pressScale()) {
                        Text("取消")
                    }
                    TextButton(onClick = onAccept, modifier = Modifier.pressScale()) {
                        Text("确定", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}



@Composable
private fun ActionRow(
    icon: Int,
    label: String,
    onClick: () -> Unit,
    labelColor: Color? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .pressScale()
            .clickable(onClick = onClick)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(painterResource(icon), contentDescription = label)
        Text(
            text = label,
            color = labelColor ?: MaterialTheme.colorScheme.onSurface,
            fontWeight = if (labelColor != null) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun ProjectActionsDialog(
    project: TripProject,
    cloudLink: CloudLink?,
    onImportMap: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onUpload: () -> Unit,
    onViewActivityId: () -> Unit,
    onCancelSync: () -> Unit,
    onUnshare: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                if (cloudLink == null) {
                    ActionRow(R.drawable.ic_cloud, "上传云端", onUpload)
                } else {
                    ActionRow(R.drawable.ic_file, "查看活动ID", onViewActivityId)
                    ActionRow(R.drawable.ic_cloud_off, "取消同步", onCancelSync)
                    if (cloudLink.role == CloudRole.Owner) {
                        ActionRow(R.drawable.ic_import, "取消分享", onUnshare)
                    }
                }
                ActionRow(R.drawable.ic_edit, "编辑", onEdit)
                ActionRow(R.drawable.ic_map, "导入地图（${project.title}）", onImportMap)
                ActionRow(R.drawable.ic_close, "删除", onDelete, labelColor = FavoriteRed)
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeleteProjectConfirm(
    project: TripProject,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "删除项目",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "确定删除 \"${project.title}\" 吗? 删除后不可恢复.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) { Text("取消") }
                TextButton(onClick = onConfirm) {
                    Text("删除", color = FavoriteRed, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}


@Composable
private fun TripAppScreen(
    project: TripProject,
    onBack: () -> Unit,
    sharedUri: Uri? = null,
    onSharedUriConsumed: () -> Unit = {},
    onRemoteMeta: (ActivityMeta) -> Unit = {}
) {
    val context = LocalContext.current
    val store = remember(project.id) { TripStore(context, project.id) }
    val cloudStore = remember(project.id) { CloudSyncStore(context) }
    val cloudIdentity = remember { SuggestionStore(context) }
    var pushJob by remember(project.id) { mutableStateOf<Job?>(null) }
    val appPrefs = remember { AppPrefs(context) }
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val states = remember(project.id) { mutableStateMapOf<String, BoothState>() }
    val customBooths = remember(project.id) { mutableStateListOf<CustomBooth>() }
    // 用户自定义的展馆显示名称/备注，按 hallId 持久化在本项目的快照里
    val hallMeta = remember(project.id) { mutableStateMapOf<String, HallMeta>() }
    val officialBoothIds = remember(project.id) { project.booths.map { it.id }.toSet() }
    var currentHall by remember(project.id) { mutableStateOf(project.halls.firstOrNull()) }
    var currentTab by remember(project.id) { mutableStateOf(TripTab.Overview) }
    var query by remember(project.id) { mutableStateOf("") }
    var searching by remember(project.id) { mutableStateOf(false) }
    var showHallPicker by remember(project.id) { mutableStateOf(false) }
    var editingHall by remember(project.id) { mutableStateOf<Hall?>(null) }
    var showFileMenu by remember(project.id) { mutableStateOf(false) }
    var showCppImport by remember(project.id) { mutableStateOf(false) }
    var showAddBooth by remember(project.id) { mutableStateOf(false) }
    var pendingAddBooth by remember(project.id) { mutableStateOf<CustomBooth?>(null) }
    var sortMode by remember(project.id) { mutableStateOf(SortMode.Default) }

    // 场馆地图（每项目一份本机配置；没在主页长按「导入地图」之前，顶栏不出现地图图标）
    val mapStore = remember(project.id) { VenueMapStore(context, project.id) }
    var mapState by remember(project.id) { mutableStateOf(mapStore.load()) }
    var showMap by remember(project.id) { mutableStateOf(false) }

    fun updateMapState(next: VenueMapState) {
        mapState = next
        mapStore.save(next)
    }

    fun currentSnapshot(): TripSnapshot =
        TripSnapshot(
            states = states.toMap(),
            customBooths = customBooths.toList(),
            booths = project.booths,
            hallMeta = hallMeta.toMap(),
            // 导出时带上项目信息，主页导入完整项目时用它还原项目名
            project = ProjectSpec(
                id = project.id,
                title = project.title,
                subtitle = project.subtitle,
                year = project.year,
                note = project.note
            )
        )

    fun activityMeta() = ActivityMeta(project.title, project.subtitle, project.year, project.note)

    // 本地保存后延迟 1.2 秒推送，避免连续操作打出一串请求
    fun scheduleCloudPush() {
        pushJob?.cancel()
        pushJob = scope.launch {
            delay(1200)
            CloudSyncManager.push(
                cloudIdentity,
                cloudStore,
                project.id,
                activityMeta(),
                store.snapshotJson(currentSnapshot())
            )
        }
    }

    fun saveSnapshot() {
        store.saveSnapshot(currentSnapshot())
        scheduleCloudPush()
    }

    fun saveSnapshotCommitted() {
        store.saveSnapshotCommitted(currentSnapshot())
    }

    fun upsertCustomBooth(booth: CustomBooth) {
        val index = customBooths.indexOfFirst { it.id == booth.id }
        if (index >= 0) customBooths[index] = booth else customBooths.add(booth)
    }

    fun syncCustomBoothState(id: String, state: BoothState) {
        val index = customBooths.indexOfFirst { it.id == id }
        if (index >= 0) {
            val booth = customBooths[index]
            customBooths[index] = booth.copy(
                note = state.note,
                planned = state.planned,
                planOrder = state.planOrder,
                startTime = state.startTime,
                endTime = state.endTime,
                completed = state.completed
            )
        }
    }

    fun updateState(id: String, transform: (BoothState) -> BoothState) {
        val next = transform(states[id] ?: BoothState())
        states[id] = next
        syncCustomBoothState(id, next)
        saveSnapshot()
    }

    fun commitAddBooth(custom: CustomBooth, isUpdate: Boolean) {
        upsertCustomBooth(custom)
        states[custom.id] = custom.asState()
        if (currentHall == null) {
            currentHall = syntheticHall(custom.hallId, hallMeta)
        }
        saveSnapshotCommitted()
        showAddBooth = false
        scope.launch {
            snackbar.showSnackbar(
                if (isUpdate) "已更新 ${custom.hallId}-${custom.boothCode}" else "已添加 ${custom.hallId}-${custom.boothCode}"
            )
        }
    }

    LaunchedEffect(project.id) {
        val snapshot = store.loadSnapshot()
        states.putAll(snapshot.states)
        customBooths.addAll(snapshot.customBooths)
        hallMeta.putAll(snapshot.hallMeta)
    }

    // 云同步：进入项目先等一下再拉，之后前台每 20 秒拉一次；有新版本就整体替换并写回本地
    LaunchedEffect(project.id) {
        delay(1200)
        while (true) {
            val remote = CloudSyncManager.pull(cloudIdentity, cloudStore, project.id).getOrNull()
            if (remote != null) {
                val snapshot = runCatching { SnapshotCodec.decode(remote.snapshot) }.getOrNull()
                if (snapshot != null) {
                    states.clear()
                    customBooths.clear()
                    hallMeta.clear()
                    states.putAll(snapshot.states)
                    customBooths.addAll(snapshot.customBooths)
                    hallMeta.putAll(snapshot.hallMeta)
                    store.saveSnapshotCommitted(snapshot)
                    onRemoteMeta(remote.meta)
                }
            }
            delay(20_000)
        }
    }

    var importKeepFavorites by remember(project.id) { mutableStateOf(true) }
    // 「保存到下载目录」在 API≤28 需要先申请权限，回调里必须用本次导出时的选择，
    // 不能复用 importKeepFavorites（那是上一次导入的选择，会串味）
    var exportKeepFavorites by remember(project.id) { mutableStateOf(true) }
    var pendingImport by remember(project.id) { mutableStateOf<TripSnapshot?>(null) }
    var showImportConflict by remember(project.id) { mutableStateOf(false) }
    var rememberImportChoice by remember(project.id) { mutableStateOf(false) }

    fun hasFavorites(snapshot: TripSnapshot): Boolean =
        snapshot.states.values.any { it.planned } || snapshot.customBooths.any { it.planned }

    fun applyImported(imported: TripSnapshot, conflict: ImportConflict) {
        imported.booths.forEach { booth ->
            if (booth.id !in officialBoothIds && customBooths.none { it.id == booth.id }) {
                val importedState = imported.states[booth.id] ?: BoothState()
                customBooths.add(
                    CustomBooth(
                        id = booth.id,
                        hallId = booth.hallId,
                        boothCode = booth.boothCode,
                        name = booth.name,
                        note = importedState.note,
                        planned = importedState.planned,
                        planOrder = importedState.planOrder,
                        startTime = importedState.startTime,
                        endTime = importedState.endTime,
                        completed = importedState.completed
                    )
                )
            }
        }
        val validStateIds = officialBoothIds + customBooths.map { it.id }
        when (conflict) {
            ImportConflict.KeepExisting -> {
                imported.states.forEach { (id, state) ->
                    if (id in validStateIds) {
                        val previous = states[id]
                        // 合并语义：本地已有的收藏一定保留，导入里带收藏的再补上（绝不减少收藏）
                        val merged = if (previous == null) state else SnapshotCodec.mergeKeepExisting(previous, state)
                        states[id] = merged
                        syncCustomBoothState(id, merged)
                    }
                }
                imported.customBooths.forEach { booth ->
                    val index = customBooths.indexOfFirst { it.id == booth.id }
                    if (index < 0) {
                        customBooths.add(booth)
                    } else {
                        customBooths[index] = SnapshotCodec.mergeKeepExisting(customBooths[index], booth)
                    }
                }
                // 展馆改名：保留本地已有的，只补本地没有的
                imported.hallMeta.forEach { (hallId, meta) ->
                    if (hallId !in hallMeta) hallMeta[hallId] = meta
                }
            }
            ImportConflict.OverwriteWithNotes -> {
                imported.states.forEach { (id, state) ->
                    if (id in validStateIds) {
                        states[id] = state
                        syncCustomBoothState(id, state)
                    }
                }
                val importedIds = imported.customBooths.map { it.id }.toSet()
                val merged = customBooths.filter { it.id !in importedIds } + imported.customBooths
                customBooths.clear()
                customBooths.addAll(merged)
                imported.hallMeta.forEach { (hallId, meta) -> hallMeta[hallId] = meta }
            }
            ImportConflict.OverwriteWithoutNotes -> {
                imported.states.forEach { (id, state) ->
                    if (id in validStateIds) {
                        val previous = states[id]
                        val next = if (previous == null) state.copy(note = "") else state.copy(note = previous.note)
                        states[id] = next
                        syncCustomBoothState(id, next)
                    }
                }
                val importedIds = imported.customBooths.map { it.id }.toSet()
                val merged = customBooths.filter { it.id !in importedIds } + imported.customBooths
                customBooths.clear()
                customBooths.addAll(merged)
                imported.hallMeta.forEach { (hallId, meta) -> hallMeta[hallId] = meta }
            }
        }
        // 兜底：导入后如果某条状态没有对应展台（文件里 booths 缺该条目），它在计划/总览里都会消失。
        // 这里补一个自定义展台，保证「归属计划的展台在总览里也能出现」。
        imported.states.keys
            .filter { id -> id !in officialBoothIds && customBooths.none { it.id == id } }
            .forEach { id ->
                val state = states[id] ?: return@forEach
                val booth = imported.booths.firstOrNull { it.id == id }
                customBooths.add(
                    CustomBooth(
                        id = id,
                        hallId = booth?.hallId ?: CppImport.DEFAULT_HALL_ID,
                        boothCode = booth?.boothCode ?: id,
                        name = booth?.name ?: id,
                        note = state.note,
                        planned = state.planned,
                        planOrder = state.planOrder,
                        startTime = state.startTime,
                        endTime = state.endTime,
                        completed = state.completed
                    )
                )
                if (booth == null && hallMeta[CppImport.DEFAULT_HALL_ID] == null) {
                    hallMeta[CppImport.DEFAULT_HALL_ID] = HallMeta("", CppImport.DEFAULT_HALL_SUBTITLE)
                }
            }
        saveSnapshotCommitted()
        currentHall = null
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) scope.launch {
            val json = store.exportJson(currentSnapshot(), exportKeepFavorites)
            val saved = saveExportToDownloads(context, project.id, json)
            snackbar.showSnackbar(if (saved) "已保存到下载目录" else "保存失败")
        }
    }

    fun importFromUri(uri: Uri) {
        scope.launch {
            val loaded = runCatching { store.importFrom(uri) }
            if (loaded.isFailure) {
                val error = loaded.exceptionOrNull()
                val reason = when (error?.message) {
                    "import file too large" -> "文件过大(上限 5MB)"
                    "import file has too many entries" -> "条目过多(上限 10000 条)"
                    "import file is nested too deeply" -> "文件嵌套层级过深"
                    else -> if (error is SecurityException) {
                        "文件无法读取, 请重新选择"
                    } else {
                        "文件无法解析, 请选择 toComic 导出的 .json 文件"
                    }
                }
                snackbar.showSnackbar("导入失败: $reason")
                return@launch
            }
            val imported = loaded.getOrThrow()
            if (imported.states.isEmpty() && imported.customBooths.isEmpty() && imported.booths.isEmpty()) {
                snackbar.showSnackbar("文件内无有效数据")
                return@launch
            }
            val keep = importKeepFavorites
            val importHasFavorites = hasFavorites(imported)
            if (keep && !importHasFavorites) {
                snackbar.showSnackbar("导入文件内无收藏信息!")
            }
            val effective = if (keep) imported else imported.copy(
                states = imported.states.mapValues { (_, state) -> state.copy(planned = false, planOrder = Int.MAX_VALUE) },
                customBooths = imported.customBooths.map { it.copy(planned = false, planOrder = Int.MAX_VALUE) }
            )
            val hasExisting = states.isNotEmpty() || customBooths.isNotEmpty()
            val remembered = appPrefs.importConflictMode?.let { raw ->
                when (raw) {
                    "keep" -> ImportConflict.KeepExisting
                    "overwrite_notes" -> ImportConflict.OverwriteWithNotes
                    "overwrite_no_notes" -> ImportConflict.OverwriteWithoutNotes
                    else -> null
                }
            }
            if (!hasExisting) {
                val applied = runCatching { applyImported(effective, ImportConflict.OverwriteWithNotes) }
                snackbar.showSnackbar(
                    if (applied.isSuccess) "已导入 ${effective.states.size + effective.customBooths.size} 条记录"
                    else "导入失败: ${applied.exceptionOrNull()?.message ?: "未知错误"}"
                )
            } else if (remembered != null) {
                val applied = runCatching { applyImported(effective, remembered) }
                val strategy = when (remembered) {
                    ImportConflict.KeepExisting -> "保留已有数据"
                    ImportConflict.OverwriteWithNotes -> "覆盖已有数据(含备注)"
                    ImportConflict.OverwriteWithoutNotes -> "覆盖已有数据(不含备注)"
                }
                snackbar.showSnackbar(
                    if (applied.isSuccess) "已按[$strategy]导入 ${effective.states.size + effective.customBooths.size} 条记录"
                    else "导入失败: ${applied.exceptionOrNull()?.message ?: "未知错误"}"
                )
            } else {
                pendingImport = effective
                rememberImportChoice = false
                showImportConflict = true
            }
        }
    }

    // 从 CPP 链接导入：摊位号做展台号，摊位名做展台名；展馆按摊位号前缀归入，无摊位号进默认展馆。
    // 每个展品只取一条参与记录，所以它永远只归属一个展馆。
    // 同一摊位（同展馆 + 同展台号 + 同摊位名）再次导入时，把新的「展品:」行并进备注，不丢信息。
    fun importFromCppLinks(links: List<String>) {
        scope.launch {
            var added = 0
            var merged = 0
            var skipped = 0
            var failed = 0
            for (link in links) {
                val exhibit = CppImport.fetchExhibit(link).getOrNull()
                if (exhibit == null) {
                    failed++
                    continue
                }
                val raw = CppImport.toCustomBooth(exhibit)
                val id = store.customBoothId(raw.hallId, raw.boothCode, raw.name)
                val existing = customBooths.firstOrNull { it.id == id }
                if (existing == null && !states.containsKey(id)) {
                    val booth = raw.copy(id = id)
                    customBooths.add(booth)
                    states[id] = booth.asState()
                    if (booth.hallId == CppImport.DEFAULT_HALL_ID) {
                        hallMeta[CppImport.DEFAULT_HALL_ID] = HallMeta("", CppImport.DEFAULT_HALL_SUBTITLE)
                    }
                    added++
                    continue
                }
                val currentNote = states[id]?.note ?: existing?.note.orEmpty()
                val mergedNote = mergeCppImportNote(currentNote, raw.note)
                if (mergedNote == null) {
                    skipped++
                } else {
                    states[id] = (states[id] ?: BoothState()).copy(note = mergedNote)
                    if (existing != null) {
                        customBooths[customBooths.indexOf(existing)] = existing.copy(note = mergedNote)
                    }
                    merged++
                }
            }
            saveSnapshotCommitted()
            currentHall = null
            showCppImport = false
            val parts = buildList {
                add("已导入 $added 个展台")
                if (merged > 0) add("合并 $merged 个")
                if (skipped > 0) add("跳过 $skipped 个")
                if (failed > 0) add("失败 $failed 个")
            }
            snackbar.showSnackbar(parts.joinToString(", "))
        }
    }

    // 用 */* 而不是 application/json：WeChat / 文件管理器 常把 .json 报成
    // application/octet-stream，用严格类型会把这些文件过滤成不可选。
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importFromUri(uri)
    }

    // 由其他应用分享进来的行程文件（ACTION_SEND / ACTION_VIEW）
    LaunchedEffect(sharedUri) {
        if (sharedUri != null) {
            onSharedUriConsumed()
            importFromUri(sharedUri)
        }
    }

    val allHalls by remember(project.id) {
        derivedStateOf { buildHalls(project.halls, customBooths, hallMeta) }
    }
    val items by remember(project.id, currentHall, currentTab, query, sortMode) {
        derivedStateOf {
            buildList(allHalls, project.booths, currentHall?.id, currentTab, query, sortMode, states, customBooths)
        }
    }

    if (showMap) {
        VenueMapScreen(
            state = mapState,
            currentHall = currentHall,
            onBack = { showMap = false },
            onChange = { next -> updateMapState(next) }
        )
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopBar(
                hall = currentHall,
                searching = searching,
                query = query,
                sortMode = sortMode,
                emptyHallLabel = if (project.halls.isEmpty()) "未设置展馆" else "全部展馆",
                onQueryChange = { query = store.normalizePunctuation(it) },
                onBackClick = onBack,
                onHallClick = { showHallPicker = true },
                onAddClick = { showAddBooth = true },
                onSearchClick = { searching = true },
                onCloseSearch = { searching = false; query = "" },
                onSortClick = {
                    sortMode = when (sortMode) {
                        SortMode.Default -> SortMode.Completion
                        SortMode.Completion -> SortMode.Time
                        SortMode.Time -> SortMode.Default
                    }
                    scope.launch {
                        snackbar.showSnackbar(
                            when (sortMode) {
                                SortMode.Default -> "已切换为默认排序"
                                SortMode.Completion -> "已切换为是否完成排序"
                                SortMode.Time -> "已切换为时间排序"
                            }
                        )
                    }
                },
                mapAvailable = mapState.imported,
                onMapClick = { showMap = true },
                onFileClick = { showFileMenu = true }
            )
        },
        bottomBar = {
            BottomTabs(currentTab = currentTab, onSelect = { currentTab = it })
        }
    ) { padding ->
        BoothList(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
            tab = currentTab,
            items = items,
            hasAnyFavorite = states.values.any { it.planned } || customBooths.any { it.planned },
            onTogglePlan = { booth ->
                updateState(booth.id) { state ->
                    if (state.planned) state.copy(planned = false, planOrder = Int.MAX_VALUE)
                    else state.copy(planned = true, planOrder = nextPlanOrder(states))
                }
            },
            onToggleCompleted = { booth ->
                updateState(booth.id) { state -> state.copy(completed = !state.completed) }
            },
            onSave = { booth, name, note, startTime, endTime ->
                val cleanName = store.normalizePunctuation(name).trim().take(16)
                val cleanNote = store.normalizePunctuation(note)
                val customIndex = customBooths.indexOfFirst { it.id == booth.id }
                if (customIndex >= 0) {
                    val custom = customBooths[customIndex]
                    customBooths[customIndex] = custom.copy(
                        name = cleanName.ifBlank { custom.name },
                        note = cleanNote,
                        startTime = startTime,
                        endTime = endTime
                    )
                    updateState(booth.id) { state ->
                        state.copy(customName = null, note = cleanNote, startTime = startTime, endTime = endTime)
                    }
                } else {
                    updateState(booth.id) { state ->
                        state.copy(
                            customName = cleanName.takeIf { it.isNotBlank() && it != booth.name },
                            note = cleanNote,
                            startTime = startTime,
                            endTime = endTime
                        )
                    }
                }
            },
            onMove = { from, to ->
                val plan = items.toMutableList()
                val moved = plan.removeAt(from)
                plan.add(to, moved)
                plan.forEachIndexed { index, ui ->
                    val next = (states[ui.booth.id] ?: BoothState()).copy(planned = true, planOrder = index)
                    states[ui.booth.id] = next
                    syncCustomBoothState(ui.booth.id, next)
                }
                saveSnapshot()
            }
        )
    }

    if (showHallPicker) {
        HallPicker(
            halls = allHalls,
            current = currentHall,
            onDismiss = { showHallPicker = false },
            onEditHall = { hall ->
                showHallPicker = false
                editingHall = hall
            },
            onPick = { hall ->
                currentHall = hall
                showHallPicker = false
            }
        )
    }
    editingHall?.let { hall ->
        EditHallDialog(
            hall = hall,
            builtIn = project.halls.any { it.id == hall.id },
            normalize = store::normalizePunctuation,
            onDismiss = {
                editingHall = null
                showHallPicker = true
            },
            onSave = { title, subtitle ->
                hallMeta[hall.id] = HallMeta(title, subtitle)
                saveSnapshotCommitted()
                if (currentHall?.id == hall.id) {
                    currentHall = buildHalls(project.halls, customBooths.toList(), hallMeta.toMap())
                        .firstOrNull { it.id == hall.id }
                }
                editingHall = null
                showHallPicker = true
            }
        )
    }
    if (showFileMenu) {
        FileMenu(
            onDismiss = { showFileMenu = false },
            onSaveExport = { keepFavorites ->
                importKeepFavorites = keepFavorites
                exportKeepFavorites = keepFavorites
                showFileMenu = false
                val hasPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ||
                    context.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
                    android.content.pm.PackageManager.PERMISSION_GRANTED
                if (hasPermission) {
                    scope.launch {
                        val json = store.exportJson(currentSnapshot(), keepFavorites)
                        val saved = saveExportToDownloads(context, project.id, json)
                        snackbar.showSnackbar(if (saved) "已保存到下载目录" else "保存失败")
                    }
                } else {
                    permissionLauncher.launch(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
            },
            onShareExport = { keepFavorites ->
                importKeepFavorites = keepFavorites
                showFileMenu = false
                scope.launch {
                    val json = store.exportJson(currentSnapshot(), keepFavorites)
                    if (!shareExportFile(context, project.id, json)) {
                        snackbar.showSnackbar("分享失败, 可改用「保存」写入下载目录")
                    }
                }
            },
            onImport = { keepFavorites ->
                importKeepFavorites = keepFavorites
                showFileMenu = false
                importLauncher.launch(arrayOf("*/*"))
            },
            onCppImport = {
                showFileMenu = false
                showCppImport = true
            }
        )
    }
    if (showCppImport) {
        CppImportDialog(
            onDismiss = { showCppImport = false },
            onImport = { links -> importFromCppLinks(links) }
        )
    }
    if (showImportConflict) {
        val imported = pendingImport
        if (imported != null) {
            ImportConflictDialog(
                rememberChoice = rememberImportChoice,
                onRememberChange = { rememberImportChoice = it },
                onChoose = { conflict ->
                    if (rememberImportChoice) {
                        appPrefs.importConflictMode = when (conflict) {
                            ImportConflict.KeepExisting -> "keep"
                            ImportConflict.OverwriteWithNotes -> "overwrite_notes"
                            ImportConflict.OverwriteWithoutNotes -> "overwrite_no_notes"
                        }
                    } else {
                        appPrefs.importConflictMode = null
                    }
                    val applied = runCatching { applyImported(imported, conflict) }
                    val strategy = when (conflict) {
                        ImportConflict.KeepExisting -> "保留已有数据"
                        ImportConflict.OverwriteWithNotes -> "覆盖已有数据(含备注)"
                        ImportConflict.OverwriteWithoutNotes -> "覆盖已有数据(不含备注)"
                    }
                    scope.launch {
                        snackbar.showSnackbar(
                            if (applied.isSuccess) {
                                "已按[$strategy]导入 ${imported.states.size + imported.customBooths.size} 条记录"
                            } else {
                                "导入失败: ${applied.exceptionOrNull()?.message ?: "未知错误"}"
                            }
                        )
                    }
                    showImportConflict = false
                    pendingImport = null
                }
            )
        }
    }
    if (showAddBooth) {
        AddBoothDialog(
            currentHall = currentHall,
            normalize = store::normalizePunctuation,
            onDismiss = { showAddBooth = false },
            onSave = { hallId, boothCode, name, note, planned ->
                val order = if (planned) nextPlanOrder(states) else Int.MAX_VALUE
                val custom = CustomBooth(
                    id = store.customBoothId(hallId, boothCode, name),
                    hallId = hallId,
                    boothCode = boothCode,
                    name = name,
                    note = note,
                    planned = planned,
                    planOrder = order
                )
                if (customBooths.any { it.id == custom.id }) {
                    pendingAddBooth = custom
                } else {
                    commitAddBooth(custom, isUpdate = false)
                }
            }
        )
    }
    pendingAddBooth?.let { custom ->
        MessageDialog(
            title = "展台已存在",
            body = "已存在展馆/展台号/名称相同的展台 \"${custom.hallId}-${custom.boothCode} ${custom.name}\", 是否更新其内容?",
            confirmLabel = "更新",
            dismissLabel = "取消",
            onDismiss = { pendingAddBooth = null },
            onConfirm = {
                pendingAddBooth = null
                commitAddBooth(custom, isUpdate = true)
            }
        )
    }
}

private fun buildList(
    halls: List<Hall>,
    booths: List<Booth>,
    hallId: String?,
    tab: TripTab,
    query: String,
    sortMode: SortMode,
    states: Map<String, BoothState>,
    customBooths: List<CustomBooth>
): List<BoothUi> {
    val normalized = query.trim().lowercase()
    val hallById = halls.associateBy { it.id }
    val customStates = customBooths.associate { it.id to it.asState() }
    val allBooths = booths + customBooths.map { it.asBooth() }
    return allBooths
        .asSequence()
        .filter { query.isNotBlank() || hallId == null || it.hallId == hallId }
        .map { booth -> BoothUi(booth, states[booth.id] ?: customStates[booth.id] ?: BoothState()) }
        .filter { tab == TripTab.Overview || it.state.planned }
        .filter { ui ->
            val hall = hallById[ui.booth.hallId]
            normalized.isBlank() || listOf(
                ui.displayCode,
                ui.booth.hallId,
                ui.booth.boothCode,
                ui.displayName,
                hall?.title.orEmpty(),
                hall?.subtitle.orEmpty(),
                ui.state.note
            )
                .any { it.lowercase().contains(normalized) }
        }
        .sortedWith(if (tab == TripTab.Plan) planComparator else sortComparator(sortMode))
        .toList()
}

private val planComparator = Comparator<BoothUi> { left, right ->
    val order = left.state.planOrder.compareTo(right.state.planOrder)
    if (order != 0) order else boothNumberComparator.compare(left, right)
}

private val completionComparator = Comparator<BoothUi> { left, right ->
    val completed = left.state.completed.compareTo(right.state.completed)
    if (completed != 0) completed else boothNumberComparator.compare(left, right)
}

private val timeComparator = Comparator<BoothUi> { left, right ->
    val leftTime = left.state.startTime.ifBlank { null }
    val rightTime = right.state.startTime.ifBlank { null }
    when {
        leftTime == null && rightTime == null -> boothNumberComparator.compare(left, right)
        leftTime == null -> 1
        rightTime == null -> -1
        else -> leftTime.compareTo(rightTime).takeIf { it != 0 } ?: boothNumberComparator.compare(left, right)
    }
}

private fun sortComparator(mode: SortMode): Comparator<BoothUi> = when (mode) {
    SortMode.Default -> boothNumberComparator
    SortMode.Completion -> completionComparator
    SortMode.Time -> timeComparator
}

private val boothNumberComparator = Comparator<BoothUi> { left, right ->
    val hall = naturalCompare(left.booth.hallId, right.booth.hallId)
    if (hall != 0) hall else {
        val code = naturalCompare(left.booth.boothCode, right.booth.boothCode)
        if (code != 0) code else left.displayName.compareTo(right.displayName, ignoreCase = true)
    }
}

private val naturalTokenRegex = Regex("\\d+|\\D+")

private fun naturalCompare(left: String, right: String): Int {
    val leftTokens = naturalTokenRegex.findAll(left).map { it.value }.toList()
    val rightTokens = naturalTokenRegex.findAll(right).map { it.value }.toList()
    val size = minOf(leftTokens.size, rightTokens.size)
    for (index in 0 until size) {
        val leftToken = leftTokens[index]
        val rightToken = rightTokens[index]
        val comparison = if (leftToken.all { it.isDigit() } && rightToken.all { it.isDigit() }) {
            compareNumericToken(leftToken, rightToken)
        } else {
            leftToken.compareTo(rightToken, ignoreCase = true)
        }
        if (comparison != 0) return comparison
    }
    return leftTokens.size.compareTo(rightTokens.size)
}

private fun compareNumericToken(left: String, right: String): Int {
    val leftNumber = left.trimStart('0').ifEmpty { "0" }
    val rightNumber = right.trimStart('0').ifEmpty { "0" }
    val length = leftNumber.length.compareTo(rightNumber.length)
    if (length != 0) return length
    val value = leftNumber.compareTo(rightNumber)
    if (value != 0) return value
    return left.length.compareTo(right.length)
}

private fun nextPlanOrder(states: Map<String, BoothState>): Int =
    (states.values.filter { it.planned && it.planOrder != Int.MAX_VALUE }.maxOfOrNull { it.planOrder } ?: -1) + 1

private const val DEFAULT_HALL_SUBTITLE = "自定义展馆"

// 内置展馆套用用户自定义的名称/备注；留空则保持内置文案。
private fun mergedHall(hall: Hall, meta: Map<String, HallMeta>): Hall {
    val override = meta[hall.id] ?: return hall
    return hall.copy(
        title = override.title.ifBlank { hall.title },
        subtitle = override.subtitle.ifBlank { hall.subtitle }
    )
}

// 只为「本次出现了自定义展台」的展馆号合成一个展馆，名称取用户自定义值。
private fun syntheticHall(hallId: String, meta: Map<String, HallMeta>): Hall {
    val override = meta[hallId]
    return Hall(
        id = hallId,
        title = override?.title.orEmpty(),
        subtitle = override?.subtitle?.ifBlank { DEFAULT_HALL_SUBTITLE } ?: DEFAULT_HALL_SUBTITLE,
        accent = 0xFF8D867A
    )
}

// 内置展馆 + 自定义展台涉及的展馆（已与内置去重，避免同名两行）。另外把用户改过名的展馆
// 也保留下来，避免删光该展馆下的自定义展台后改名成果丢失。
private fun buildHalls(
    builtIn: List<Hall>,
    customBooths: List<CustomBooth>,
    meta: Map<String, HallMeta>
): List<Hall> {
    val builtInIds = builtIn.map { it.id }.toSet()
    val extraIds = (customBooths.map { it.hallId } + meta.keys)
        .distinct()
        .filter { it.isNotBlank() && it !in builtInIds }
        .sorted()
    return builtIn.map { mergedHall(it, meta) } + extraIds.map { syntheticHall(it, meta) }
}

private fun hallLabel(hall: Hall): String =
    listOf(hall.id, hall.title).filter { it.isNotBlank() }.joinToString(" ")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopBar(
    hall: Hall?,
    searching: Boolean,
    query: String,
    sortMode: SortMode,
    emptyHallLabel: String = "未设置展馆",
    mapAvailable: Boolean = false,
    onQueryChange: (String) -> Unit,
    onHallClick: () -> Unit,
    onBackClick: (() -> Unit)? = null,
    onAddClick: () -> Unit,
    onSearchClick: () -> Unit,
    onCloseSearch: () -> Unit,
    onSortClick: () -> Unit,
    onMapClick: () -> Unit = {},
    onFileClick: () -> Unit
) {
    // 顶栏本来就被 4 个图标挤得只剩 ~80dp 给展馆胶囊；要再放地图图标时把按钮统一收成 40dp，
    // 否则胶囊会被挤到几乎看不见。
    val buttonSize = if (mapAvailable) 40.dp else 48.dp
    val gap = if (mapAvailable) 0.dp else 2.dp
    val edge = if (mapAvailable) 8.dp else 14.dp
    val buttonModifier = Modifier.pressScale().size(buttonSize)
    val iconModifier = if (mapAvailable) Modifier.size(20.dp) else Modifier

    Surface(color = MaterialTheme.colorScheme.background) {
        // 这个开关是 Boolean：true 时 IconButton 强制 48dp 触控区；关掉后按钮就是 40dp 视觉尺寸。
        CompositionLocalProvider(LocalMinimumInteractiveComponentEnforcement provides !mapAvailable) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = edge, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                if (searching) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(22.dp),
                        placeholder = { Text("搜索展馆号, 名称, 备注") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
                    )
                    IconButton(onClick = onCloseSearch, modifier = buttonModifier) {
                        Icon(painterResource(R.drawable.ic_close), contentDescription = "关闭搜索", modifier = iconModifier)
                    }
                } else {
                    if (onBackClick != null) {
                        IconButton(onClick = onBackClick, modifier = buttonModifier) {
                            Icon(painterResource(R.drawable.ic_back), contentDescription = "返回", modifier = iconModifier)
                        }
                    }
                    Capsule(
                        text = hall?.let(::hallLabel) ?: emptyHallLabel,
                        color = hall?.let { Color(it.accent) } ?: MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        onClick = onHallClick
                    )
                    if (mapAvailable) {
                        IconButton(onClick = onMapClick, modifier = buttonModifier) {
                            Icon(painterResource(R.drawable.ic_map), contentDescription = "场馆地图", modifier = iconModifier)
                        }
                    }
                    IconButton(onClick = onAddClick, modifier = buttonModifier) {
                        Icon(painterResource(R.drawable.ic_add), contentDescription = "添加展台", modifier = iconModifier)
                    }
                    IconButton(onClick = onSearchClick, modifier = buttonModifier) {
                        Icon(painterResource(R.drawable.ic_search), contentDescription = "搜索", modifier = iconModifier)
                    }
                    IconButton(onClick = onSortClick, modifier = buttonModifier) {
                        Icon(
                            painterResource(
                                when (sortMode) {
                                    SortMode.Default -> R.drawable.ic_sort_default
                                    SortMode.Completion -> R.drawable.ic_sort_done
                                    SortMode.Time -> R.drawable.ic_sort_time
                                }
                            ),
                            contentDescription = "排序",
                            modifier = iconModifier
                        )
                    }
                    IconButton(onClick = onFileClick, modifier = buttonModifier) {
                        Icon(painterResource(R.drawable.ic_file), contentDescription = "导入导出", modifier = iconModifier)
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomTabs(currentTab: TripTab, onSelect: (TripTab) -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TripTab.values().forEach { tab ->
                val selected = tab == currentTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                        .pressScale()
                        .clickable { onSelect(tab) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BoothList(
    modifier: Modifier,
    tab: TripTab,
    items: List<BoothUi>,
    hasAnyFavorite: Boolean,
    onTogglePlan: (Booth) -> Unit,
    onToggleCompleted: (Booth) -> Unit,
    onSave: (Booth, String, String, String, String) -> Unit,
    onMove: (Int, Int) -> Unit
) {
    if (items.isEmpty()) {
        Box(modifier = modifier.padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
                // 区分「真的没有收藏」和「有收藏但被当前展馆过滤掉了」
                text = when {
                    tab == TripTab.Plan && hasAnyFavorite -> "当前展馆下没有收藏, 切到「全部展馆」查看"
                    tab == TripTab.Plan -> "收藏展台后会出现在这里"
                    else -> "没有匹配的展台"
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(items, key = { _, item -> item.booth.id }) { index, item ->
            BoothCard(
                modifier = Modifier.then(
                    if (tab == TripTab.Plan) {
                        Modifier.animateItemPlacement().dragReorder(index, items.size, onMove)
                    } else {
                        Modifier
                    }
                ),
                item = item,
                onTogglePlan = { onTogglePlan(item.booth) },
                onToggleCompleted = { onToggleCompleted(item.booth) },
                onSave = { name, note, startTime, endTime ->
                    onSave(item.booth, name, note, startTime, endTime)
                }
            )
        }
    }
}

private fun Modifier.dragReorder(index: Int, count: Int, onMove: (Int, Int) -> Unit): Modifier = pointerInput(index, count) {
    var current = index
    var accumulatedY = 0f
    detectDragGesturesAfterLongPress(
        onDrag = { change, dragAmount ->
            change.consume()
            accumulatedY += dragAmount.y
            if (accumulatedY > 34 && current < count - 1) {
                onMove(current, current + 1)
                current += 1
                accumulatedY -= 34
            } else if (accumulatedY < -34 && current > 0) {
                onMove(current, current - 1)
                current -= 1
                accumulatedY += 34
            }
        }
    )
}

private fun Modifier.pressScale(): Modifier = composed {
    val context = LocalContext.current
    var pressed by remember { mutableStateOf(false) }
    val reduceMotion = remember { reduceMotionEnabled(context) }
    val animationSpec = if (reduceMotion) tween<Float>(0) else spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = animationSpec,
        label = "pressScale"
    )
    this
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                pressed = true
                try {
                    do {
                        val event = awaitPointerEvent()
                    } while (event.changes.any { it.pressed })
                } finally {
                    pressed = false
                }
            }
        }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
}

private fun reduceMotionEnabled(context: Context): Boolean =
    runCatching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }.getOrDefault(false)

@Composable
private fun BoothCard(
    modifier: Modifier,
    item: BoothUi,
    onTogglePlan: () -> Unit,
    onToggleCompleted: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var editing by remember(item.booth.id) { mutableStateOf(false) }
    var name by remember(item.displayName) { mutableStateOf(item.displayName) }
    var note by remember(item.state.note) { mutableStateOf(item.state.note) }
    var startHour by remember(item.state.startTime.substringBefore(":")) { mutableStateOf(item.state.startTime.substringBefore(":")) }
    var startMin by remember(item.state.startTime.substringAfter(":", "")) { mutableStateOf(item.state.startTime.substringAfter(":", "")) }
    var endHour by remember(item.state.endTime.substringBefore(":")) { mutableStateOf(item.state.endTime.substringBefore(":")) }
    var endMin by remember(item.state.endTime.substringAfter(":", "")) { mutableStateOf(item.state.endTime.substringAfter(":", "")) }
    var timeError by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val reduceMotion = remember { reduceMotionEnabled(context) }
    val heartColor by animateColorAsState(
        targetValue = if (item.state.planned) FavoriteRed else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = if (reduceMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "heartColor"
    )
    val heartScale = remember(item.booth.id) { Animatable(1f) }
    val haptic = LocalHapticFeedback.current
    val completedColor by animateColorAsState(
        targetValue = if (item.state.completed) Color(0xFF66CCFF) else MaterialTheme.colorScheme.surfaceVariant,
        animationSpec = if (reduceMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "completedColor"
    )
    LaunchedEffect(item.state.planned) {
        if (reduceMotion) {
            heartScale.snapTo(1f)
            return@LaunchedEffect
        }
        if (item.state.planned) {
            heartScale.snapTo(1f)
            heartScale.animateTo(
                targetValue = 1.12f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessHigh
                )
            )
            heartScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessHigh
                )
            )
        } else {
            heartScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    // 首行要放「编号胶囊 + 名字 + 三个按钮」：名字装不下时，编号和名字各占一行。
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val headerCode = if (item.booth.hallId == CppImport.DEFAULT_HALL_ID) {
        item.booth.boothCode
    } else {
        item.displayCode
    }
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val nameStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
        val codeStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = CodeFont, fontWeight = FontWeight.Bold)
        val stackedHeader = with(density) {
            val nameWidth = textMeasurer.measure(text = name, style = nameStyle).size.width
            val codeWidth = textMeasurer.measure(text = headerCode, style = codeStyle).size.width
            val pillWidth = minOf(codeWidth + 28.dp.roundToPx(), 110.dp.roundToPx())
            val actionsWidth = 3 * 48.dp.roundToPx() + 4 * 6.dp.roundToPx()
            // 卡片内容区的左右内边距 10dp 不算进约束，要自己扣掉
            nameWidth > constraints.maxWidth - 20.dp.roundToPx() - pillWidth - actionsWidth
        }
        val cardHeight = when {
            !stackedHeader -> 216.dp
            editing -> 276.dp
            else -> 244.dp
        }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(cardHeight)
            .shadow(1.dp, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp)),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // 首行按内容高度走（可能是一行，也可能是编号+名字两行），剩下的高度给时间与备注
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // 默认展馆不显示 DEFAULT 前缀；编号限宽，否则 CPP 那种长编号会把展台名挤到几乎没有宽度
                Capsule(
                    text = headerCode,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.widthIn(max = if (stackedHeader) 120.dp else 110.dp),
                    onClick = null
                )
                if (stackedHeader) {
                    // 名字在下一行独占整宽，这一行只把三个按钮顶到右边
                    Spacer(Modifier.weight(1f))
                } else if (editing) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = sanitizeLength(it, 24) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp)
                    )
                } else {
                    Text(
                        text = item.displayName,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        // 单行 + 省略号：名字再长也不会把这一行撑破
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                  FilledTonalIconButton(
                      onClick = {
                          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                          onToggleCompleted()
                      },
                      modifier = Modifier.pressScale(),
                      colors = IconButtonDefaults.filledTonalIconButtonColors(
                          containerColor = completedColor
                      )
                  ) {
                      Icon(
                          painterResource(R.drawable.ic_check),
                          contentDescription = if (item.state.completed) "未完成" else "完成",
                          tint = if (item.state.completed) Color(0xFF0D3B54) else MaterialTheme.colorScheme.onSurfaceVariant
                      )
                  }
                FilledTonalIconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onTogglePlan()
                    },
                    modifier = Modifier.pressScale(),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = if (item.state.planned) FavoriteRed.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Icon(
                        painterResource(if (item.state.planned) R.drawable.ic_heart_filled else R.drawable.ic_heart),
                        contentDescription = if (item.state.planned) "取消收藏" else "收藏",
                        tint = heartColor,
                        modifier = Modifier.graphicsLayer {
                            scaleX = heartScale.value
                            scaleY = heartScale.value
                        }
                    )
                }
                // 编辑/保存放在这一行的最右侧
                IconButton(
                    onClick = {
                        if (editing) {
                            val startValid = timePartsValid(startHour, startMin, allow2400 = false)
                            val endValid = timePartsValid(endHour, endMin, allow2400 = true)
                            val startTime = composeTime(startHour, startMin)
                            val endTime = composeTime(endHour, endMin)
                            val inverted = startValid && endValid &&
                                startTime.isNotBlank() && endTime.isNotBlank() && startTime > endTime
                            if (startValid && endValid && !inverted) {
                                onSave(
                                    name,
                                    note,
                                    startTime,
                                    endTime
                                )
                                timeError = false
                                editing = false
                            } else {
                                timeError = true
                            }
                        } else {
                            editing = true
                        }
                    },
                    modifier = Modifier.pressScale()
                ) {
                    Icon(painterResource(if (editing) R.drawable.ic_save else R.drawable.ic_edit), contentDescription = if (editing) "保存" else "编辑")
                }
            }
                if (stackedHeader) {
                    if (editing) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = sanitizeLength(it, 24) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp)
                        )
                    } else {
                        Text(
                            text = item.displayName,
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            // 独占一行，最多两行，再长才省略
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(2f),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .width(118.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (editing) {
                        TimeFieldPair(
                            hour = startHour,
                            minute = startMin,
                            onHourChange = { startHour = sanitizeHour(it, 23) },
                            onMinuteChange = { startMin = sanitizeMinute(it) }
                        )
                        Text(
                            text = "至",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TimeFieldPair(
                            hour = endHour,
                            minute = endMin,
                            onHourChange = { endHour = sanitizeHour(it, 24) },
                            onMinuteChange = { endMin = sanitizeMinute(it) }
                        )
                        if (timeError) {
                            Text(
                                text = "00:00-24:00",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    } else {
                        Text(
                            text = item.state.startTime.ifBlank { "--:--" },
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = CodeFont),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Text(
                            text = "至",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = item.state.endTime.ifBlank { "--:--" },
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = CodeFont),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
                if (editing) {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = sanitizeLength(it, 500) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        shape = RoundedCornerShape(12.dp),
                        placeholder = { Text("备注") }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f))
                            .pressScale()
                            .clickable { editing = true }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = item.state.note,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun TimeFieldPair(
    hour: String,
    minute: String,
    onHourChange: (String) -> Unit,
    onMinuteChange: (String) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TimeDigitField(value = hour, onValueChange = onHourChange)
        Text(
            text = ":",
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = CodeFont),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TimeDigitField(value = minute, onValueChange = onMinuteChange)
    }
}

@Composable
private fun TimeDigitField(value: String, onValueChange: (String) -> Unit) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.width(46.dp),
        singleLine = true,
        textStyle = MaterialTheme.typography.titleSmall.copy(fontFamily = CodeFont, textAlign = TextAlign.Center),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        decorationBox = { inner ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = "00",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = CodeFont),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    inner()
                }
            }
        }
    )
}

private fun sanitizeDigits(raw: String): String = raw.filter { it.isDigit() }.take(2)

private fun sanitizeLength(raw: String, max: Int): String = raw.take(max)

private const val CPP_NOTE_MARK = "来源: https://www.allcpp.cn/"

/**
 * 同一摊位的第二个展品：把新的「展品:」行并进已有备注。
 * 只处理导入生成的备注（带 CPP 来源标记），用户改写过的备注原样不动 —— 返回 null 表示没有可合并的内容。
 */
private fun mergeCppImportNote(current: String, incoming: String): String? {
    if (current.isBlank() || !current.contains(CPP_NOTE_MARK)) return null
    val missing = incoming.split('\n')
        .map { it.trim() }
        .filter { it.startsWith("展品:") && it.length > 3 && !current.contains(it) }
    if (missing.isEmpty()) return null
    return (current.trimEnd() + "\n" + missing.joinToString("\n")).take(500)
}

private fun sanitizeHour(raw: String, max: Int): String {
    val digits = raw.filter { it.isDigit() }.take(2)
    if (digits.isEmpty()) return ""
    val value = digits.toIntOrNull() ?: return ""
    return if (value > max) max.toString().padStart(2, '0') else digits
}

private fun sanitizeMinute(raw: String): String = sanitizeHour(raw, 59)

private fun composeTime(hour: String, minute: String): String =
    if (hour.isBlank() && minute.isBlank()) "" else "${hour.padStart(2, '0')}:${minute.padStart(2, '0')}"

private fun timePartsValid(hour: String, minute: String, allow2400: Boolean): Boolean {
    if (hour.isBlank() && minute.isBlank()) return true
    if (hour.isBlank() || minute.isBlank()) return false
    val hours = hour.toIntOrNull() ?: return false
    val minutes = minute.toIntOrNull() ?: return false
    if (minutes > 59) return false
    if (hours == 24) return allow2400 && minutes == 0
    return hours in 0..23
}


@Composable
private fun Capsule(text: String, color: Color, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(color.copy(alpha = 0.16f))
            .then(if (onClick != null) Modifier.pressScale().clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = color,
            fontFamily = CodeFont,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HallPicker(
    halls: List<Hall>,
    current: Hall?,
    onDismiss: () -> Unit,
    onEditHall: (Hall) -> Unit,
    onPick: (Hall?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "选择展馆",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            if (halls.isEmpty()) {
                Text(
                    text = "暂无展馆",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(8.dp)
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (current == null) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant)
                        .pressScale()
                        .clickable { onPick(null) }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("全部展馆", fontWeight = FontWeight.SemiBold)
                    Text("查看本项目所有展台", color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                halls.forEach { hall ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (hall == current) Color(hall.accent).copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant)
                                .pressScale()
                                .clickable { onPick(hall) }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = hallLabel(hall),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Text(
                                text = hall.subtitle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.End,
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .weight(1f, fill = false)
                            )
                        }
                        IconButton(onClick = { onEditHall(hall) }, modifier = Modifier.pressScale()) {
                            Icon(painterResource(R.drawable.ic_edit), contentDescription = "编辑展馆名称")
                        }
                    }
                }
            }
            TextButton(onClick = onDismiss) { Text("完成") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditHallDialog(
    hall: Hall,
    builtIn: Boolean,
    normalize: (String) -> String,
    onDismiss: () -> Unit,
    onSave: (title: String, subtitle: String) -> Unit
) {
    var title by remember(hall.id) { mutableStateOf(hall.title) }
    var subtitle by remember(hall.id) { mutableStateOf(hall.subtitle) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "编辑展馆",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = hall.id,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = CodeFont),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (builtIn) "将覆盖内置展馆的文案, 留空则恢复默认" else "留空则显示「$DEFAULT_HALL_SUBTITLE」",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = normalize(sanitizeLength(it, 40)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                label = { Text("名称") },
                placeholder = { Text(hall.id) }
            )
            OutlinedTextField(
                value = subtitle,
                onValueChange = { subtitle = normalize(sanitizeLength(it, 100)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                label = { Text("备注") },
                placeholder = { Text(if (builtIn) hall.subtitle else DEFAULT_HALL_SUBTITLE) }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) { Text("取消") }
                TextButton(onClick = { onSave(title.trim(), subtitle.trim()) }) {
                    Text("保存", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddProjectDialog(
    initial: TripProject? = null,
    normalize: (String) -> String,
    onDismiss: () -> Unit,
    onJoin: () -> Unit,
    onSave: (title: String, year: String, subtitle: String, note: String) -> Unit
) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title ?: "") }
    var year by remember(initial?.id) { mutableStateOf(initial?.year ?: "") }
    var subtitle by remember(initial?.id) { mutableStateOf(initial?.subtitle ?: "") }
    var note by remember(initial?.id) { mutableStateOf(initial?.note ?: "") }
    val cleanTitle = normalize(title).trim()
    val cleanYear = normalize(year).trim()
    val cleanSubtitle = normalize(subtitle).trim()
    val cleanNote = normalize(note)
    val focusManager = LocalFocusManager.current

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (initial == null) "添加项目" else "编辑项目",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = normalize(sanitizeLength(it, 100)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                label = { Text("名称") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
            )
            OutlinedTextField(
                value = year,
                onValueChange = { year = normalize(sanitizeLength(it, 40)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                label = { Text("时间") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
            )
            OutlinedTextField(
                value = subtitle,
                onValueChange = { subtitle = normalize(sanitizeLength(it, 100)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                label = { Text("地点") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = normalize(sanitizeLength(it, 500)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp),
                shape = RoundedCornerShape(18.dp),
                label = { Text("备注") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() }
                )
            )
            if (initial == null) {
                ActionRow(R.drawable.ic_import, "导入活动ID", onJoin)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) { Text("取消") }
                TextButton(
                    enabled = cleanTitle.isNotBlank(),
                    onClick = { onSave(cleanTitle, cleanYear, cleanSubtitle, cleanNote) }
                ) {
                    Text("保存")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JoinActivityDialog(
    onDismiss: () -> Unit,
    onJoin: (String) -> Unit
) {
    var raw by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val cleaned = raw.filter { it.isDigit() }.take(CloudLink.ID_LENGTH)
    val valid = CloudLink.isValidActivityId(cleaned)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { if (!busy) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "导入活动ID",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "输入 12 位数字活动ID 即可加入同一个活动；参与期间大家都能查看和编辑共享备注。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = cleaned,
                onValueChange = { raw = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !busy,
                shape = RoundedCornerShape(18.dp),
                label = { Text("活动ID") },
                placeholder = { Text("12 位数字") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss, enabled = !busy) { Text("取消") }
                TextButton(
                    enabled = !busy && valid,
                    onClick = {
                        busy = true
                        onJoin(cleaned)
                    }
                ) {
                    Text(if (busy) "加入中…" else "加入", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddBoothDialog(
    currentHall: Hall?,
    normalize: (String) -> String,
    onDismiss: () -> Unit,
    onSave: (hallId: String, boothCode: String, name: String, note: String, planned: Boolean) -> Unit
) {
    var hallId by remember(currentHall?.id ?: "") { mutableStateOf(currentHall?.id ?: "") }
    var boothCode by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var planned by remember { mutableStateOf(false) }
    val cleanHallId = normalize(hallId).trim().uppercase()
    val cleanBoothCode = normalize(boothCode).trim().uppercase()
    val cleanName = normalize(name).trim()
    val cleanNote = normalize(note)
    val canSave = cleanHallId.isNotBlank() && cleanBoothCode.isNotBlank() && cleanName.isNotBlank()
    val focusManager = LocalFocusManager.current

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "添加展台",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            OutlinedTextField(
                value = hallId,
                onValueChange = { hallId = normalize(sanitizeLength(it, 20)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                label = { Text("展馆") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
            )
            OutlinedTextField(
                value = boothCode,
                onValueChange = { boothCode = normalize(sanitizeLength(it, 20)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                label = { Text("展台号") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = normalize(sanitizeLength(it, 100)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                label = { Text("展台名称") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = normalize(sanitizeLength(it, 500)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp),
                shape = RoundedCornerShape(18.dp),
                label = { Text("备注") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() }
                )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .pressScale()
                    .clickable { planned = !planned }
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Checkbox(checked = planned, onCheckedChange = { planned = it })
                Text("加入计划", fontWeight = FontWeight.SemiBold)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) { Text("取消") }
                TextButton(
                    enabled = canSave,
                    onClick = { onSave(cleanHallId, cleanBoothCode, cleanName, cleanNote, planned) }
                ) {
                    Text("保存")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FileMenu(
    onDismiss: () -> Unit,
    onSaveExport: (Boolean) -> Unit,
    onShareExport: (Boolean) -> Unit,
    onImport: (Boolean) -> Unit,
    onCppImport: () -> Unit
) {
    var mode by remember { mutableStateOf(FileMode.Export) }
    var keepFavorites by remember { mutableStateOf(true) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(
              modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 20.dp, vertical = 16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Text(
                text = "数据文件",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FileMenuSegment(
                    label = "导出",
                    icon = R.drawable.ic_export,
                    selected = mode == FileMode.Export,
                    modifier = Modifier.weight(1f),
                    onClick = { mode = FileMode.Export }
                )
                FileMenuSegment(
                    label = "导入",
                    icon = R.drawable.ic_import,
                    selected = mode == FileMode.Import,
                    modifier = Modifier.weight(1f),
                    onClick = { mode = FileMode.Import }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FileMenuSegment(
                    label = "保留收藏",
                    icon = R.drawable.ic_heart,
                    selected = keepFavorites,
                    modifier = Modifier.weight(1f),
                    onClick = { keepFavorites = true }
                )
                FileMenuSegment(
                    label = "不保留收藏",
                    icon = R.drawable.ic_heart,
                    selected = !keepFavorites,
                    modifier = Modifier.weight(1f),
                    onClick = { keepFavorites = false }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (mode == FileMode.Import) {
                    TextButton(onClick = onDismiss, modifier = Modifier.pressScale()) { Text("取消") }
                    TextButton(
                        onClick = { onImport(keepFavorites) },
                        modifier = Modifier.pressScale()
                    ) {
                        Text("导入", fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    TextButton(
                        onClick = { onShareExport(keepFavorites) },
                        modifier = Modifier.pressScale()
                    ) {
                        Text("分享")
                    }
                    TextButton(
                        onClick = { onSaveExport(keepFavorites) },
                        modifier = Modifier.pressScale()
                    ) {
                        Text("保存", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            // 分享页最下面：从 CPP 链接导入展品（按摊位号前缀归入展馆）
            FileMenuSegment(
                label = "从 CPP 链接导入",
                icon = R.drawable.ic_import,
                selected = false,
                modifier = Modifier.fillMaxWidth(),
                onClick = onCppImport
            )
            Text(
                text = "粘贴 icp.red 短链或 allcpp.cn/d/… 链接：摊位号作展台号、摊位名作展台名，展馆按摊位号前缀归入，无摊位号进默认展馆",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CppImportDialog(
    onDismiss: () -> Unit,
    onImport: (List<String>) -> Unit
) {
    var text by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val links = remember(text) {
        text.split('\n', ' ', '\t', '\r')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }
    Dialog(onDismissRequest = { if (!busy) onDismiss() }) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "从 CPP 链接导入",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "每行一个链接，支持 icp.red 短链或 www.allcpp.cn/d/… ；摊位号作展台号、摊位名作展台名，展馆按摊位号前缀归入",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (!busy) text = it },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy,
                    maxLines = 6,
                    shape = RoundedCornerShape(18.dp),
                    label = { Text("CPP 链接") },
                    placeholder = { Text("https://icp.red/qkSBTvItA") }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss, enabled = !busy, modifier = Modifier.pressScale()) {
                        Text("取消")
                    }
                    TextButton(
                        onClick = {
                            busy = true
                            onImport(links)
                        },
                        enabled = !busy && links.isNotEmpty(),
                        modifier = Modifier.pressScale()
                    ) {
                        Text(if (busy) "导入中…" else "导入", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun FileMenuSegment(
    label: String,
    icon: Int,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .pressScale()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ImportConflictDialog(
    rememberChoice: Boolean,
    onRememberChange: (Boolean) -> Unit,
    onChoose: (ImportConflict) -> Unit
) {
    Dialog(onDismissRequest = { }) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "导入冲突",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            ConflictOption("保留已有数据", ImportConflict.KeepExisting, onChoose)
            ConflictOption("覆盖已有数据(含备注)", ImportConflict.OverwriteWithNotes, onChoose)
            ConflictOption("覆盖已有数据(不含备注)", ImportConflict.OverwriteWithoutNotes, onChoose)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .pressScale()
                    .clickable { onRememberChange(!rememberChoice) }
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Checkbox(checked = rememberChoice, onCheckedChange = onRememberChange)
                Text("是否记住我的选择", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
}

@Composable
private fun ConflictOption(label: String, conflict: ImportConflict, onChoose: (ImportConflict) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .pressScale()
            .clickable { onChoose(conflict) }
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(label, fontWeight = FontWeight.SemiBold)
    }
}
