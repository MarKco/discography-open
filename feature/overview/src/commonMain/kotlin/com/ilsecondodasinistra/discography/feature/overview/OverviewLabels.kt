package com.ilsecondodasinistra.discography.feature.overview

import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_status_person_ended
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_status_person_active
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_status_other
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_status_group_ended
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_status_group_active
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_pressing_reissue
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_pressing_original
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_others
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_format_ten_inch
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_format_single_lp
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_format_seven_inch
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_format_other
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_format_multi_lp
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_format_double_lp
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_format_box_set
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_country_yugoslavia
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_country_world
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_country_ussr
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_country_usa_canada
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_country_us
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_country_uk_ireland
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_country_uk_europe
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_country_uk
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_country_scandinavia
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_country_germany_austria_switzerland
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_country_europe
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_country_czech_republic
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_country_benelux
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_country_australia_new_zealand
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_condition_very_good_plus
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_condition_very_good
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_condition_poor
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_condition_near_mint
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_condition_mint
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_condition_good_plus
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_condition_good
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_condition_fair
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_age_value
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.feature_overview_age_before
import com.ilsecondodasinistra.discography.feature.overview.generated.resources.Res
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import org.jetbrains.compose.resources.stringResource
import com.ilsecondodasinistra.discography.core.model.FormatCategory
import com.ilsecondodasinistra.discography.core.model.OverviewDimension
import com.ilsecondodasinistra.discography.core.model.OverviewStats
import com.ilsecondodasinistra.discography.core.ui.isoCountryLabel
import java.util.Locale

@Composable
internal fun groupLabel(dimension: OverviewDimension, key: String, unknown: String): String {
    if (key.isEmpty()) return unknown
    if (key == OverviewStats.OTHERS_KEY) return stringResource(Res.string.feature_overview_others)
    return when (dimension) {
        OverviewDimension.Decade, OverviewDimension.ArtistFormation -> "${key}s"
        OverviewDimension.ArtistStatus -> stringResource(
            when (key) {
                "GroupActive" -> Res.string.feature_overview_status_group_active
                "GroupEnded" -> Res.string.feature_overview_status_group_ended
                "PersonActive" -> Res.string.feature_overview_status_person_active
                "PersonEnded" -> Res.string.feature_overview_status_person_ended
                else -> Res.string.feature_overview_status_other
            },
        )
        OverviewDimension.AgeAtRelease ->
            if (key == "-1") stringResource(Res.string.feature_overview_age_before) else stringResource(Res.string.feature_overview_age_value, key.toInt())
        OverviewDimension.Country -> countryLabel(key)
        OverviewDimension.ArtistCountry -> isoCountryLabel(key)
        OverviewDimension.Format -> stringResource(
            when (FormatCategory.valueOf(key)) {
                FormatCategory.SingleLp -> Res.string.feature_overview_format_single_lp
                FormatCategory.DoubleLp -> Res.string.feature_overview_format_double_lp
                FormatCategory.MultiLp -> Res.string.feature_overview_format_multi_lp
                FormatCategory.BoxSet -> Res.string.feature_overview_format_box_set
                FormatCategory.TenInch -> Res.string.feature_overview_format_ten_inch
                FormatCategory.SevenInch -> Res.string.feature_overview_format_seven_inch
                FormatCategory.Other -> Res.string.feature_overview_format_other
            },
        )
        OverviewDimension.Condition -> stringResource(
            when (key) {
                "Mint" -> Res.string.feature_overview_condition_mint
                "NearMint" -> Res.string.feature_overview_condition_near_mint
                "VeryGoodPlus" -> Res.string.feature_overview_condition_very_good_plus
                "VeryGood" -> Res.string.feature_overview_condition_very_good
                "GoodPlus" -> Res.string.feature_overview_condition_good_plus
                "Good" -> Res.string.feature_overview_condition_good
                "Fair" -> Res.string.feature_overview_condition_fair
                else -> Res.string.feature_overview_condition_poor
            },
        )
        OverviewDimension.Pressing -> stringResource(
            if (key == "Reissue") Res.string.feature_overview_pressing_reissue else Res.string.feature_overview_pressing_original,
        )
        else -> key
    }
}

/** Discogs words countries in English ("Italy", "UK", "US"); shown in Italian when we know the name. */
@Composable
internal fun countryLabel(name: String): String =
    DISCOGS_COUNTRIES[name]?.let { stringResource(it) } ?: ISO_BY_ENGLISH_NAME[name] ?: name

/** English country name → Italian, from the ISO list. */
internal val ISO_BY_ENGLISH_NAME: Map<String, String> by lazy {
    Locale.getISOCountries().associate { code ->
        val locale = Locale.Builder().setRegion(code).build()
        locale.getDisplayCountry(Locale.ENGLISH) to locale.getDisplayCountry(italian)
    }
}

/** Discogs names that aren't (or differ from) an ISO country name. */
internal val DISCOGS_COUNTRIES = mapOf(
    "UK" to Res.string.feature_overview_country_uk,
    "US" to Res.string.feature_overview_country_us,
    "USA" to Res.string.feature_overview_country_us,
    "Europe" to Res.string.feature_overview_country_europe,
    "USSR" to Res.string.feature_overview_country_ussr,
    "Czech Republic" to Res.string.feature_overview_country_czech_republic,
    "Yugoslavia" to Res.string.feature_overview_country_yugoslavia,
    "UK & Europe" to Res.string.feature_overview_country_uk_europe,
    "UK & Ireland" to Res.string.feature_overview_country_uk_ireland,
    "USA & Canada" to Res.string.feature_overview_country_usa_canada,
    "Australia & New Zealand" to Res.string.feature_overview_country_australia_new_zealand,
    "Scandinavia" to Res.string.feature_overview_country_scandinavia,
    "Benelux" to Res.string.feature_overview_country_benelux,
    "Worldwide" to Res.string.feature_overview_country_world,
    "Germany, Austria, & Switzerland" to Res.string.feature_overview_country_germany_austria_switzerland,
)
