package com.example.pantrypulse

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

@RunWith(JUnit4::class)
class MealPlannerTest {
    @Test fun expiredItemsNeverEnterMealSelection() {
        val now=1000L
        val items=listOf(Food(name="Expired",expiry=999),Food(name="Exact",expiry=1000),Food(name="Fresh",expiry=1001))
        assertEquals(listOf("Fresh"),MealPlanner.eligible(items,now).map { it.name })
    }
    @Test fun selectionRescuesEarliestThreeItems() {
        val items=listOf(40L,10L,30L,20L).map { Food(name=it.toString(),expiry=it) }
        assertEquals(listOf("10","20","30"),MealPlanner.eligible(items,0).map { it.name })
    }
    @Test fun offlineRecipeExcludesRawChickenAndExpiredVegetables() {
        val now=System.currentTimeMillis()
        val chicken=Food(name="Chicken breast",expiry=now+DAY)
        val expired=Food(name="Spinach",expiry=now-DAY)
        val pepper=Food(name="Bell pepper",expiry=now+2*DAY)
        val meal=MealPlanner.local(listOf(chicken,expired,pepper))!!
        assertEquals(listOf(pepper.id),meal.ids)
        assertEquals(4,meal.steps.size)
        assertTrue(meal.minutes<=15)
    }
    @Test fun noOfflineRecipeForRawMeatAlone() {
        assertNull(MealPlanner.local(listOf(Food(name="Raw chicken",expiry=System.currentTimeMillis()+DAY))))
    }
    @Test fun emptyInventoryHasNoRecipe() {
        assertNull(MealPlanner.local(emptyList()))
        assertTrue(MealPlanner.eligible(emptyList()).isEmpty())
    }
}
