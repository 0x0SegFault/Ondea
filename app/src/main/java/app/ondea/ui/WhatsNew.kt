package app.ondea.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import app.ondea.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Released versions. Their notes are the store changelogs, copied into the app at build time
 * (see `changelogAssets` in app/build.gradle.kts). Add each new version here when you release it;
 * ReleasesTest checks that the list and the changelog files agree.
 */
object Releases {
    data class Release(val code: Int, val name: String, val date: String)

    /** Oldest first. */
    val all = listOf(
        Release(1, "1.0.0", "2026-11-21"),
        Release(2, "1.1.0", "2026-11-21"),
        Release(3, "1.2.0", "2026-11-21"),
        Release(4, "1.3.0", "2026-11-27"),
        Release(5, "1.4.0", "2026-11-27"),
        Release(6, "1.5.0", "2026-12-05"),
    )

    fun currentCode(context: Context): Int =
        PackageInfoCompat.getLongVersionCode(context.packageManager.getPackageInfo(context.packageName, 0)).toInt()

    /** Versions to show after an update: all after [lastSeen], or only the latest if [lastSeen] is not set. */
    fun unseen(lastSeen: Int, current: Int): List<Release> {
        if (lastSeen >= current) return emptyList()
        val newer = all.filter { it.code in (lastSeen + 1)..current }
        return if (lastSeen == 0) newer.takeLast(1) else newer
    }

    /** One line per change, in the app language (English if there is no translation). */
    fun notes(context: Context, code: Int): List<String> {
        fun read(lang: String) = runCatching {
            context.assets.open("changelogs/$lang/$code.txt").bufferedReader().use { it.readLines() }
        }.getOrNull()
        val lines = read(context.getString(R.string.changelog_language)) ?: read("en-US") ?: emptyList()
        return lines.map { it.trim() }.filter { it.isNotEmpty() }
    }
}

@Composable
private fun ReleaseNotes(release: Releases.Release, showTitle: Boolean) {
    val context = LocalContext.current
    val notes = remember(release.code) { Releases.notes(context, release.code) }
    val date = remember(release.date) {
        LocalDate.parse(release.date).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (showTitle) {
            Text(stringResource(R.string.whats_new_version, release.name, date), style = MaterialTheme.typography.titleSmall)
        }
        notes.forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("•", style = MaterialTheme.typography.bodyMedium)
                Text(line, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Shown once after an update: what changed, in a few lines. */
@Composable
fun WhatsNewDialog(releases: List<Releases.Release>, onDismiss: () -> Unit, onShowAll: () -> Unit) {
    val newest = releases.last()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.whats_new_title, newest.name)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                releases.reversed().forEach { ReleaseNotes(it, showTitle = releases.size > 1) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton(onClick = onShowAll) { Text(stringResource(R.string.whats_new_all)) } },
    )
}

/** Every version, newest first. Opened from Settings → About. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangelogSheet(onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(stringResource(R.string.whats_new_row), style = MaterialTheme.typography.titleLarge)
            Releases.all.reversed().forEach { ReleaseNotes(it, showTitle = true) }
        }
    }
}
