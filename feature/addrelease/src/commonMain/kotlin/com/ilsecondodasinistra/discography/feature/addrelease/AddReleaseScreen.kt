package com.ilsecondodasinistra.discography.feature.addrelease

import com.ilsecondodasinistra.discography.feature.addrelease.generated.resources.feature_addrelease_tracks
import com.ilsecondodasinistra.discography.feature.addrelease.generated.resources.feature_addrelease_title
import com.ilsecondodasinistra.discography.feature.addrelease.generated.resources.feature_addrelease_search
import com.ilsecondodasinistra.discography.feature.addrelease.generated.resources.feature_addrelease_purchase_hint
import com.ilsecondodasinistra.discography.feature.addrelease.generated.resources.feature_addrelease_purchase
import com.ilsecondodasinistra.discography.feature.addrelease.generated.resources.feature_addrelease_paste
import com.ilsecondodasinistra.discography.feature.addrelease.generated.resources.feature_addrelease_owned_one
import com.ilsecondodasinistra.discography.feature.addrelease.generated.resources.feature_addrelease_owned_many
import com.ilsecondodasinistra.discography.feature.addrelease.generated.resources.feature_addrelease_loading
import com.ilsecondodasinistra.discography.feature.addrelease.generated.resources.feature_addrelease_link
import com.ilsecondodasinistra.discography.feature.addrelease.generated.resources.feature_addrelease_hint
import com.ilsecondodasinistra.discography.feature.addrelease.generated.resources.feature_addrelease_error_rate_limited
import com.ilsecondodasinistra.discography.feature.addrelease.generated.resources.feature_addrelease_error_other
import com.ilsecondodasinistra.discography.feature.addrelease.generated.resources.feature_addrelease_error_not_found
import com.ilsecondodasinistra.discography.feature.addrelease.generated.resources.feature_addrelease_error_no_token
import com.ilsecondodasinistra.discography.feature.addrelease.generated.resources.feature_addrelease_error_no_link
import com.ilsecondodasinistra.discography.feature.addrelease.generated.resources.feature_addrelease_error_network
import com.ilsecondodasinistra.discography.feature.addrelease.generated.resources.feature_addrelease_cancel
import com.ilsecondodasinistra.discography.feature.addrelease.generated.resources.feature_addrelease_back
import com.ilsecondodasinistra.discography.feature.addrelease.generated.resources.feature_addrelease_adding
import com.ilsecondodasinistra.discography.feature.addrelease.generated.resources.feature_addrelease_add
import com.ilsecondodasinistra.discography.feature.addrelease.generated.resources.Res
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.backhandler.BackHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilsecondodasinistra.discography.core.designsystem.theme.OverlineStyle
import com.ilsecondodasinistra.discography.core.model.PurchaseInput
import com.ilsecondodasinistra.discography.core.ui.CatalogImage
import com.ilsecondodasinistra.discography.core.ui.LocalPurchaseActions
import com.ilsecondodasinistra.discography.core.ui.PurchaseFormFields
import com.ilsecondodasinistra.discography.core.ui.PurchaseInputSaver
import com.ilsecondodasinistra.discography.core.ui.StatusBarScrim
import kotlinx.coroutines.launch

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
internal fun AddReleaseScreen(viewModel: AddReleaseViewModel, onBack: () -> Unit, onAdded: (String) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val back = {
        viewModel.cancel()
        onBack()
    }
    BackHandler(onBack = back)
    // What the user says about the purchase while they look at the preview; saved together with the release.
    var purchase by rememberSaveable(stateSaver = PurchaseInputSaver) { mutableStateOf(PurchaseInput()) }
    val purchaseActions = LocalPurchaseActions.current
    val shops by remember(purchaseActions) { purchaseActions.shops }.collectAsState(initial = emptyList())
    LaunchedEffect(viewModel) { viewModel.addedFlow.collect(onAdded) }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 64.dp, bottom = 32.dp, start = 20.dp, end = 20.dp),
        ) {
            Text(stringResource(Res.string.feature_addrelease_title), style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(Res.string.feature_addrelease_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(20.dp))
            val busy = state.phase == AddPhase.Loading || state.phase == AddPhase.Adding
            OutlinedTextField(
                value = state.text,
                onValueChange = viewModel::setText,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(Res.string.feature_addrelease_link)) },
                singleLine = true,
                enabled = !busy,
                trailingIcon = {
                    IconButton(onClick = {
                        clipboard.getText()?.text?.trim()?.takeIf { it.isNotEmpty() }?.let(viewModel::setText)
                    }, enabled = !busy) {
                        Icon(Icons.Rounded.ContentPaste, stringResource(Res.string.feature_addrelease_paste))
                    }
                },
            )
            state.error?.let {
                Spacer(Modifier.height(8.dp))
                Text(stringResource(it.message()), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(12.dp))
            when (state.phase) {
                AddPhase.Input -> FilledTonalButton(
                    onClick = viewModel::search,
                    enabled = state.text.isNotBlank(),
                    modifier = Modifier.align(Alignment.End),
                ) { Text(stringResource(Res.string.feature_addrelease_search)) }
                AddPhase.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(Res.string.feature_addrelease_loading), style = MaterialTheme.typography.bodyMedium)
                }
                AddPhase.Preview, AddPhase.Adding -> state.release?.let { release ->
                    Preview(release)
                    Spacer(Modifier.height(24.dp))
                    Text(
                        stringResource(Res.string.feature_addrelease_purchase).uppercase(),
                        style = OverlineStyle,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        stringResource(Res.string.feature_addrelease_purchase_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                    )
                    PurchaseFormFields(purchase, { purchase = it }, shops)
                    Spacer(Modifier.height(20.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = back, enabled = state.phase == AddPhase.Preview) {
                            Text(stringResource(Res.string.feature_addrelease_cancel))
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { viewModel.confirm(purchase.takeUnless { it.isUntouched }?.toEdit()) },
                            enabled = state.phase == AddPhase.Preview && purchase.isValid,
                        ) {
                            Text(stringResource(if (state.phase == AddPhase.Adding) Res.string.feature_addrelease_adding else Res.string.feature_addrelease_add))
                        }
                    }
                }
            }
        }
        StatusBarScrim()
        FilledTonalIconButton(onClick = back, modifier = Modifier.statusBarsPadding().padding(12.dp).size(44.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.feature_addrelease_back))
        }
    }
}

@Composable
private fun Preview(release: com.ilsecondodasinistra.discography.core.data.discogs.PreparedRelease) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        CatalogImage(
            path = release.coverPath,
            contentDescription = release.title,
            modifier = Modifier.width(132.dp).aspectRatio(1f).clip(RoundedCornerShape(12.dp)),
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(release.artist.uppercase(), style = OverlineStyle, color = MaterialTheme.colorScheme.primary)
            Text(release.title, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            val details = listOfNotNull(
                release.year?.toString(),
                release.formatDisplay.takeIf { it.isNotBlank() },
                release.label.takeIf { it.isNotBlank() },
                release.catalogNumber.takeIf { it.isNotBlank() },
                release.trackCount.takeIf { it > 0 }?.let { stringResource(Res.string.feature_addrelease_tracks, it) },
            )
            details.forEach {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    if (release.ownedCount > 0) {
        Spacer(Modifier.height(12.dp))
        Text(
            if (release.ownedCount == 1) stringResource(Res.string.feature_addrelease_owned_one)
            else stringResource(Res.string.feature_addrelease_owned_many, release.ownedCount),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.tertiary,
        )
    }
}

private fun AddError.message() = when (this) {
    AddError.NoToken -> Res.string.feature_addrelease_error_no_token
    AddError.NoLink -> Res.string.feature_addrelease_error_no_link
    AddError.NotFound -> Res.string.feature_addrelease_error_not_found
    AddError.RateLimited -> Res.string.feature_addrelease_error_rate_limited
    AddError.Network -> Res.string.feature_addrelease_error_network
    AddError.Other -> Res.string.feature_addrelease_error_other
}
