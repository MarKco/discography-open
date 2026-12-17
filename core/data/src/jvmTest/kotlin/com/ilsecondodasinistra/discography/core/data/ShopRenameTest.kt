package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.model.Shop
import org.junit.Assert.assertEquals
import org.junit.Test

class ShopRenameTest {
    private val shops = listOf(Shop(1, "Amazon"), Shop(2, "Dischi del Borgo"), Shop(3, "Spazio 33"))

    @Test
    fun aNewNameIsARename() {
        assertEquals(ShopRename.Rename("Marte"), planShopRename(shops, 2, "Marte"))
    }

    @Test
    fun onlyTheCaseChangingIsStillARename() {
        assertEquals(ShopRename.Rename("amazon"), planShopRename(shops, 1, "amazon"))
    }

    @Test
    fun theNameOfAnotherShopMergesIgnoringCase() {
        assertEquals(ShopRename.Merge(shops[0]), planShopRename(shops, 2, " AMAZON "))
    }

    @Test
    fun theSameNameChangesNothing() {
        assertEquals(ShopRename.Unchanged, planShopRename(shops, 1, "Amazon"))
    }

    @Test
    fun blankNamesAndUnknownShopsAreInvalid() {
        assertEquals(ShopRename.Invalid, planShopRename(shops, 1, "   "))
        assertEquals(ShopRename.Invalid, planShopRename(shops, 99, "X"))
    }

    @Test
    fun spacesAreCollapsed() {
        assertEquals(ShopRename.Rename("Fiera del disco"), planShopRename(shops, 3, "  Fiera   del  disco "))
    }
}
