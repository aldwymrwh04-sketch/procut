package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AspectRatioPreset
import com.example.data.model.ResolutionPreset
import com.example.data.model.TimelineState
import com.example.data.model.VideoClip
import com.example.localization.AppLanguage
import com.example.localization.ArabicStrings
import com.example.localization.EnglishStrings
import com.example.localization.stringsForLanguage
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `app launches in Arabic RTL without crashing`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
    composeRule.waitForIdle()
    // Verify Arabic default UI is rendered (both hero CTA and action button contain newProject text)
    val nodes = composeRule.onAllNodesWithText(ArabicStrings.newProject, substring = true)
      .fetchSemanticsNodes()
    assertTrue("Expected Arabic new project UI to be rendered", nodes.isNotEmpty())
    composeRule.onNodeWithText(ArabicStrings.settings).performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText(ArabicStrings.languageSetting).assertIsDisplayed()
  }

  @Test
  fun `localization returns Arabic and English strings`() {
    assertEquals(ArabicStrings, stringsForLanguage(AppLanguage.AR))
    assertEquals(EnglishStrings, stringsForLanguage(AppLanguage.EN))
    assertEquals("مشروع جديد", stringsForLanguage(AppLanguage.AR).newProject)
    assertEquals("New Project", stringsForLanguage(AppLanguage.EN).newProject)
  }

  @Test
  fun `moshi roundtrips timeline state`() {
    val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    val adapter = moshi.adapter(TimelineState::class.java)
    val state = TimelineState(
      clips = listOf(
        VideoClip(
          mediaAssetId = "asset-1",
          sourcePath = "/tmp/sample.mp4",
          displayName = "sample.mp4",
          sourceDurationMs = 5000L
        )
      ),
      aspectRatio = AspectRatioPreset.RATIO_9_16,
      fps = 60,
      resolution = ResolutionPreset.FHD_1080
    )
    val json = adapter.toJson(state)
    val decoded = adapter.fromJson(json)
    assertEquals(state.clips.size, decoded?.clips?.size)
    assertEquals(AspectRatioPreset.RATIO_9_16, decoded?.aspectRatio)
    assertEquals(60, decoded?.fps)
  }
}
