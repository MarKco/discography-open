package com.ilsecondodasinistra.discography.feature.collection

import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_color_pink
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_color_red
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_color_orange
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_color_yellow
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_color_green
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_color_light_blue
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_color_blue
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_color_violet
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_color_white
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_color_grey
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_color_black
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.Res
import com.ilsecondodasinistra.discography.core.model.ColorFamily
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

private val ColorFamily.label: StringResource
    get() = when (this) {
        ColorFamily.Pink -> Res.string.feature_collection_color_pink
        ColorFamily.Red -> Res.string.feature_collection_color_red
        ColorFamily.Orange -> Res.string.feature_collection_color_orange
        ColorFamily.Yellow -> Res.string.feature_collection_color_yellow
        ColorFamily.Green -> Res.string.feature_collection_color_green
        ColorFamily.LightBlue -> Res.string.feature_collection_color_light_blue
        ColorFamily.Blue -> Res.string.feature_collection_color_blue
        ColorFamily.Violet -> Res.string.feature_collection_color_violet
        ColorFamily.White -> Res.string.feature_collection_color_white
        ColorFamily.Grey -> Res.string.feature_collection_color_grey
        ColorFamily.Black -> Res.string.feature_collection_color_black
    }

/** The names the side scroller shows when the list is by colour. */
internal suspend fun colorNames(): Map<ColorFamily, String> = ColorFamily.entries.associateWith { getString(it.label) }
