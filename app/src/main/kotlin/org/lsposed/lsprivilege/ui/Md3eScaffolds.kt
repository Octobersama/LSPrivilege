@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.lsposed.lsprivilege.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
internal fun Md3eSubpageScaffold(
    title: String,
    onBack: () -> Unit,
    imePadding: Boolean = true,
    contentTopPadding: Dp = Md3eSpacing.xs,
    contentBottomPadding: Dp = Md3eSpacing.lg,
    content: LazyListScope.() -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    Md3eTopBarBackButton(onClick = onBack)
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .then(if (imePadding) Modifier.imePadding() else Modifier)
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = md3ePagePadding(
                paddingValues,
                top = contentTopPadding,
                bottom = contentBottomPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(Md3eSpacing.md),
            content = content,
        )
    }
}
