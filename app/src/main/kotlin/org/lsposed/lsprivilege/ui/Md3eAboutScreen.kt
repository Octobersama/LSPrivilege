package org.lsposed.lsprivilege.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.lsposed.lsprivilege.BuildConfig
import org.lsposed.lsprivilege.R

@Composable
internal fun Md3eAboutScreen(onBack: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    val projectLinks = aboutProjectLinks()
    val originLinks = aboutOriginLinks()
    val licenseLinks = aboutLicenseLinks()
    Md3eSubpageScaffold(
        title = stringResource(R.string.about),
        onBack = onBack,
        imePadding = false,
        contentTopPadding = 0.dp,
        contentBottomPadding = 0.dp,
    ) {
        item(key = "hero") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = Md3eSpacing.md),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    modifier = Modifier.size(80.dp),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = colorResource(R.color.launcher_icon_background),
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_launcher_foreground),
                            contentDescription = null,
                            modifier = Modifier.requiredSize(120.dp),
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.app_name),
                    modifier = Modifier.padding(top = Md3eSpacing.sm),
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    modifier = Modifier.padding(top = Md3eSpacing.xxs),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item(key = "project") {
            Md3eSection(stringResource(R.string.about_project)) {
                Md3eAboutLinks(projectLinks, uriHandler::openUri)
            }
        }
        item(key = "origins") {
            Md3eSection(stringResource(R.string.about_origins)) {
                Md3eAboutLinks(originLinks, uriHandler::openUri)
            }
        }
        item(key = "licenses") {
            Md3eSection(stringResource(R.string.about_open_source)) {
                Md3eAboutLinks(licenseLinks, uriHandler::openUri)
            }
        }
        item(key = "copyright") {
            Text(
                text = stringResource(R.string.opensource_info),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Md3eSpacing.lg, vertical = Md3eSpacing.md),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item(key = "bottom-space") {
            Spacer(Modifier.height(Md3eSpacing.lg).navigationBarsPadding())
        }
    }
}

@Composable
private fun Md3eAboutLinks(
    links: List<AboutLink>,
    onOpen: (String) -> Unit,
) {
    Md3eGroup {
        links.forEach { link ->
            item(key = link.url) {
                Md3eChevronRow(
                    title = link.title,
                    summary = link.summary,
                    summaryStyle = MaterialTheme.typography.bodySmall,
                    onClick = { onOpen(link.url) },
                )
            }
        }
    }
}