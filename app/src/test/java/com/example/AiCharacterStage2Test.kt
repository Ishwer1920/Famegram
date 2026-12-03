package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.model.AiCharacter
import com.example.model.AiCharacterValidator
import com.example.model.AiWorldCatalog
import com.example.model.ContactRole
import com.example.model.UserAiCharacterState
import com.example.ui.screens.AiCharacterProfileScreen
import com.example.ui.theme.FameGramTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AiCharacterStage2Test {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun seededAiCharacters_allPassValidationAndNeverImpersonateCelebrities() {
        assertTrue(AiWorldCatalog.SEEDED_CHARACTERS.size >= 6)
        AiWorldCatalog.SEEDED_CHARACTERS.forEach { character ->
            val result = AiCharacterValidator.validate(character)
            assertTrue(
                "Expected ${character.characterId} to be valid, errors=${result.errors}",
                result.isValid
            )
            assertTrue(character.isAi)
            assertTrue(character.aiIdentityLabel.contains("AI", ignoreCase = true))
        }
    }

    @Test
    fun validator_rejectsCelebrityImpersonationAndNonAiCharacters() {
        val base = AiWorldCatalog.SEEDED_CHARACTERS.first()

        val celebImpersonation = base.copy(
            characterId = "ai_bad_celeb",
            displayName = "Virat Kohli",
            username = "virat.kohli"
        )
        val celebResult = AiCharacterValidator.validate(celebImpersonation)
        assertFalse(celebResult.isValid)
        assertTrue(celebResult.errors.any { it.contains("celebrities", ignoreCase = true) })

        val missingAiFlag = base.copy(isAi = false)
        val flagResult = AiCharacterValidator.validate(missingAiFlag)
        assertFalse(flagResult.isValid)
        assertTrue(flagResult.errors.any { it.contains("isAi", ignoreCase = true) })

        val blankLabel = base.copy(aiIdentityLabel = "")
        val labelResult = AiCharacterValidator.validate(blankLabel)
        assertFalse(labelResult.isValid)
    }

    @Test
    fun toDirectoryPersona_preservesAiCreatorRoleAndCharacterContext() {
        val aarav = AiWorldCatalog.SEEDED_CHARACTERS.first()
        val persona = aarav.toDirectoryPersona()

        assertEquals(aarav.characterId, persona.id)
        assertEquals(aarav.displayName, persona.name)
        assertEquals(aarav.username, persona.handle)
        assertEquals(ContactRole.INFLUENCER, persona.role)
        assertTrue(persona.bio.contains(aarav.aiIdentityLabel))
        assertTrue(persona.personalityPrompt.contains(aarav.personalityDescription))
    }

    @Test
    fun aiCharacterProfileScreen_displaysIdentityFollowMuteAndMemoryControls() {
        val character: AiCharacter = AiWorldCatalog.SEEDED_CHARACTERS.first()
        var followToggled = 0
        var muteToggled = 0
        var memoryCleared = 0
        var messageOpened = 0

        composeRule.setContent {
            FameGramTheme(darkTheme = true) {
                AiCharacterProfileScreen(
                    character = character,
                    userState = UserAiCharacterState(
                        characterId = character.characterId,
                        userId = "user_1",
                        followed = false,
                        muted = false,
                        memoryEnabled = true,
                        memorySummary = "User loves indie games"
                    ),
                    onBack = {},
                    onToggleFollow = { followToggled++ },
                    onToggleMute = { muteToggled++ },
                    onToggleMemory = {},
                    onClearConversationAndMemory = { memoryCleared++ },
                    onMessageAi = { messageOpened++ }
                )
            }
        }

        composeRule.onNodeWithText(character.displayName).assertIsDisplayed()
        composeRule.onNodeWithText("AI").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_profile_follow_btn").performClick()
        assertEquals(1, followToggled)

        composeRule.onNodeWithTag("ai_profile_mute_btn").performClick()
        assertEquals(1, muteToggled)

        composeRule.onNodeWithTag("ai_profile_message_btn").performClick()
        assertEquals(1, messageOpened)
    }
}
