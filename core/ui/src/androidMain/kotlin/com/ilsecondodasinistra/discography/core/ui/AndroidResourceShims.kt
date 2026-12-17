package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/*
 * Temporary: the feature modules still own Android string resources (`R.string.x`). These overloads take those ids; they go away when the
 * features move to Compose resources.
 */

/** [SegmentedChoice] whose labels are Android string resource ids. */
@JvmName("SegmentedChoiceAndroidRes")
@Composable
fun <T> SegmentedChoice(options: List<Pair<T, Int>>, selected: T, onSelected: (T) -> Unit) {
    SegmentedChoice(options.map { (value, id) -> value to stringResource(id) }, selected, onSelected)
}
