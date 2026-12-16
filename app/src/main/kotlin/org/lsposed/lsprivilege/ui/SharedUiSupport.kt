package org.lsposed.lsprivilege.ui

import android.content.pm.PackageManager
import android.graphics.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.core.graphics.createBitmap
import org.lsposed.lsprivilege.R
import org.lsposed.lsprivilege.data.ManagerScanner
import org.lsposed.lsprivilege.domain.model.ThemeMode
import org.lsposed.lsprivilege.domain.model.UiStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal data class AboutLink(
    val title: String,
    val summary: String,
    val url: String,
)

@Composable
internal fun aboutProjectLinks(): List<AboutLink> = listOf(
    AboutLink(
        title = stringResource(R.string.about_source_code),
        summary = "github.com/LSPosed/LSPrivilege",
        url = "https://github.com/LSPosed/LSPrivilege",
    ),
)

@Composable
internal fun aboutOriginLinks(): List<AboutLink> = listOf(
    AboutLink("CyberMeowfia", "github.com/NebuSec/CyberMeowfia", "https://github.com/NebuSec/CyberMeowfia"),
    AboutLink(
        "ghostlock-oneplus",
        "github.com/JoinChang/ghostlock-oneplus",
        "https://github.com/JoinChang/ghostlock-oneplus",
    ),
    AboutLink(
        "CVE-2026-43499-popsicle",
        "github.com/x-spy/CVE-2026-43499-popsicle",
        "https://github.com/x-spy/CVE-2026-43499-popsicle",
    ),
)

@Composable
internal fun aboutLicenseLinks(): List<AboutLink> = listOf(
    AboutLink(
        "Apache License 2.0",
        "github.com/LSPosed/LSPrivilege/LICENSE",
        "https://github.com/LSPosed/LSPrivilege/blob/main/LICENSE",
    ),
    AboutLink("miuix", "github.com/compose-miuix-ui/miuix", "https://github.com/compose-miuix-ui/miuix"),
    AboutLink("Shizuku", "github.com/RikkaApps/Shizuku", "https://github.com/RikkaApps/Shizuku"),
    AboutLink(
        "Typesafe Config",
        "github.com/lightbend/config",
        "https://github.com/lightbend/config",
    ),
    AboutLink(
        "Apache Commons Compress",
        "commons.apache.org/proper/commons-compress",
        "https://commons.apache.org/proper/commons-compress/",
    ),
)

@Composable
internal fun uiStyleLabel(style: UiStyle): String = stringResource(
    when (style) {
        UiStyle.MIUIX -> R.string.ui_style_miuix
        UiStyle.MATERIAL_EXPRESSIVE -> R.string.ui_style_material
    },
)

@Composable
internal fun themeModeLabel(mode: ThemeMode): String = stringResource(
    when (mode) {
        ThemeMode.SYSTEM -> R.string.theme_mode_system
        ThemeMode.LIGHT -> R.string.theme_mode_light
        ThemeMode.DARK -> R.string.theme_mode_dark
    },
)

internal data class ManagerPickerGroups(
    val magisk: List<ManagerScanner.Candidate>,
    val compatible: List<ManagerScanner.Candidate>,
    val visibleIncompatible: List<ManagerScanner.Candidate>,
    val crossFamily: List<ManagerScanner.Candidate>,
    val anyCrossFamily: Boolean,
    val anyIncompatible: Boolean,
)

internal fun managerPickerGroups(
    candidates: List<ManagerScanner.Candidate>,
    nonGki: Boolean,
    showAll: Boolean,
): ManagerPickerGroups {
    val visible = candidates.filter { ManagerScanner.isVisibleInPicker(it, nonGki, showAll) }
    val selectable = visible.filter { ManagerScanner.isSelectable(it, nonGki) }
    val crossFamily = visible.filterNot { ManagerScanner.isSelectable(it, nonGki) }
    val magisk = selectable.filter { it.kind == ManagerScanner.Kind.MAGISK }
    val compatible = selectable.filter { it.kind != ManagerScanner.Kind.MAGISK && it.hasKsud }
    val incompatible = selectable.filter { it.kind != ManagerScanner.Kind.MAGISK && !it.hasKsud }
    return ManagerPickerGroups(
        magisk = magisk,
        compatible = compatible,
        visibleIncompatible = if (showAll) incompatible else emptyList(),
        crossFamily = crossFamily,
        anyCrossFamily = candidates.any { !ManagerScanner.isSelectable(it, nonGki) },
        anyIncompatible = candidates.any {
            ManagerScanner.isSelectable(it, nonGki) &&
                it.kind != ManagerScanner.Kind.MAGISK && !it.hasKsud
        },
    )
}

internal fun loadManagerIcon(packageManager: PackageManager, packageName: String): ImageBitmap? =
    runCatching {
        val drawable = packageManager.getApplicationIcon(packageName)
        val width = maxOf(drawable.intrinsicWidth, 1)
        val height = maxOf(drawable.intrinsicHeight, 1)
        createBitmap(width, height).also { bitmap ->
            drawable.setBounds(0, 0, width, height)
            drawable.draw(Canvas(bitmap))
        }
    }.getOrNull()?.asImageBitmap()

/* Field reference and validation rules live in the repository docs; pick the
 * page matching the system language. */
private const val ProfileDocsBase =
    "https://github.com/LSPosed/LSPrivilege/blob/main/docs/kernel_profiles/"

internal fun profileDocsUrl(): String =
    ProfileDocsBase + if (Locale.getDefault().language == "zh") {
        "PROFILE_SCHEMA_ZH.md"
    } else {
        "PROFILE_SCHEMA.md"
    }

internal fun releaseSummary(releases: List<String>): String {
    if (releases.isEmpty()) return ""
    val head = releases.take(3).joinToString(", ")
    return if (releases.size > 3) "$head +${releases.size - 3}" else head
}

internal fun formatFileSize(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    else -> "$bytes B"
}

internal fun formatProfileTime(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(millis))

/** Shared back ordering for dialogs, sheets and the active screen. */
internal fun handleAppBack(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
    onScreenBack: () -> Unit,
) {
    when {
        state.executionSheetVisible -> {
            if (state.executionSheetDismissible) actions.onCloseExecutionSheet()
        }

        state.overwriteDialogVisible -> actions.onOverwriteDismiss()
        state.dialogVisible -> actions.onDialogDismiss()
        state.userProfileDeleteTarget != null -> actions.onUserProfileDeleteDismiss()
        else -> onScreenBack()
    }
}
