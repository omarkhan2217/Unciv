package com.unciv.logic.automation.city

import com.unciv.logic.city.City
import com.unciv.logic.civilization.Civilization
import com.unciv.logic.map.tile.RoadStatus
import com.unciv.testing.BaseTestRunner
import com.unciv.testing.TestGame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(BaseTestRunner::class)
class ConstructionAutomationTest {
    private val testGame = TestGame()
    private lateinit var civInfo: Civilization
    private lateinit var capital: City
    private lateinit var cityA: City
    private lateinit var cityB: City

    @Before
    fun setUp() {
        testGame.makeHexagonalMap(3)
        civInfo = testGame.addCiv()
        civInfo.tech.addTechnology("The Wheel") // Required to form trade routes
        capital = testGame.addCity(civInfo, testGame.getTile(0, 0))
        cityA = testGame.addCity(civInfo, testGame.getTile(0, 2))
        cityB = testGame.addCity(civInfo, testGame.getTile(0, -2))
    }

    private fun connectCitiesToCapital() {
        testGame.getTile(0, 1).roadStatus = RoadStatus.Road
        testGame.getTile(0, -1).roadStatus = RoadStatus.Road
        civInfo.cache.updateCitiesConnectedToCapital()
    }

    private fun City.chooseConstruction(): String {
        cityConstructions.editQueue { clear() } // An earlier choice would be kept
        ConstructionAutomation(cityConstructions).chooseNextConstruction()
        return cityConstructions.currentConstructionName()
    }

    @Test
    fun `stats from trade routes only count with a connected city`() {
        val building = testGame.createBuilding("[+200 Science] from each Trade Route")
        assertNotEquals(building.name, cityA.chooseConstruction())

        connectCitiesToCapital()
        assertEquals(building.name, cityA.chooseConstruction())
    }

    @Test
    fun `stats from trade routes count for every connected city`() {
        connectCitiesToCapital()
        cityB.isPuppet = true // Puppets have trade routes too
        val building = testGame.createBuilding("[+10 Science] from each Trade Route")
        testGame.createBuilding().science = 15f // Better than one trade route, worse than two
        assertEquals(building.name, capital.chooseConstruction())
    }

    @Test
    fun `stats from trade routes in this city do not count in the capital`() {
        connectCitiesToCapital()
        val building = testGame.createBuilding("[+200 Science] from each Trade Route <in this city>")
        assertEquals(building.name, cityA.chooseConstruction())
        assertNotEquals(building.name, capital.chooseConstruction())
    }

    @Test
    fun `conditionals of stats from trade routes are checked on the connected city`() {
        connectCitiesToCapital()
        val building = testGame.createBuilding("[+200 Science] from each Trade Route <in cities without a [Palace]>")
        assertEquals(building.name, capital.chooseConstruction())
    }
}
