package com.ilsecondodasinistra.discography.core.catalog

import com.ilsecondodasinistra.discography.core.model.PurchaseKind
import kotlinx.serialization.Serializable

/**
 * A hand-made answer for a note the parser could not read (`tools/purchase-overrides.json`).
 * It applies to the copy with this [instanceKey] **and** [dateAdded], so a catalog of another
 * collection that happens to share a release id never picks it up. Fields that are set replace what
 * the parser found; the review flags are always cleared (somebody looked at it). [label] and [why]
 * are only there for the human reading the file.
 */
@Serializable
data class PurchaseOverride(
    val instanceKey: String,
    val dateAdded: String,
    val kind: PurchaseKind? = null,
    val shop: String? = null,
    val date: String? = null,
    val priceCents: Int? = null,
    /** Epoch millis of a correction that must reach rows the user never edited since (see [PurchaseDto.fixedAt]). */
    val fixedAt: Long? = null,
    val label: String? = null,
    val why: String? = null,
)

/** [dto] (what the parser found, if anything) corrected by [override]. */
fun applyOverride(dto: PurchaseDto?, override: PurchaseOverride): PurchaseDto {
    val base = dto ?: PurchaseDto(kind = PurchaseKind.Purchased)
    val kind = override.kind ?: base.kind
    return PurchaseDto(
        kind = kind,
        shop = override.shop ?: base.shop,
        date = override.date ?: base.date,
        // Only a purchase has a price: a gift or an inheritance drops the amount the parser read.
        priceCents = (override.priceCents ?: base.priceCents).takeIf { kind == PurchaseKind.Purchased },
        review = emptyList(),
        fixedAt = override.fixedAt ?: base.fixedAt,
    )
}

/** The overrides that belong to a collection record, keyed by `instanceKey`. */
fun overridesFor(overrides: List<PurchaseOverride>, record: RecordDto): PurchaseOverride? =
    overrides.firstOrNull { it.instanceKey == record.instanceKey && it.dateAdded == record.dateAdded }
