package de.elmouddene.umrah

import android.app.Application
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.platform.app.InstrumentationRegistry
import de.elmouddene.umrah.core.City
import de.elmouddene.umrah.core.DocCategory
import de.elmouddene.umrah.core.DocumentEntry
import de.elmouddene.umrah.core.EntryKind
import de.elmouddene.umrah.core.EntryType
import de.elmouddene.umrah.core.Guide
import de.elmouddene.umrah.core.InfoField
import de.elmouddene.umrah.core.LockGate
import de.elmouddene.umrah.core.MimeTypes
import de.elmouddene.umrah.core.RoundCounter
import de.elmouddene.umrah.core.Templates
import de.elmouddene.umrah.core.TripEntry
import de.elmouddene.umrah.core.itemsOf
import de.elmouddene.umrah.core.of
import de.elmouddene.umrah.data.PageSource
import de.elmouddene.umrah.ui.AppRoot
import de.elmouddene.umrah.ui.AppViewModel
import de.elmouddene.umrah.ui.DesignId
import de.elmouddene.umrah.ui.DetailScreen
import de.elmouddene.umrah.ui.DocumentsScreen
import de.elmouddene.umrah.ui.EditScreen
import de.elmouddene.umrah.ui.EditValues
import de.elmouddene.umrah.ui.EmergencyScreen
import de.elmouddene.umrah.ui.EntryEditScreen
import de.elmouddene.umrah.ui.FamilyScreen
import de.elmouddene.umrah.ui.GuideScreen
import de.elmouddene.umrah.ui.HomeScreen
import de.elmouddene.umrah.ui.ListScreen
import de.elmouddene.umrah.ui.ListsScreen
import de.elmouddene.umrah.ui.LocalReveal
import de.elmouddene.umrah.ui.LockScreen
import de.elmouddene.umrah.ui.NotesScreen
import de.elmouddene.umrah.ui.PlanScreen
import de.elmouddene.umrah.ui.Reveal
import de.elmouddene.umrah.ui.SettingsScreen
import de.elmouddene.umrah.ui.ShowScreen
import de.elmouddene.umrah.ui.Tab
import de.elmouddene.umrah.ui.Tabs
import de.elmouddene.umrah.ui.UiState
import de.elmouddene.umrah.ui.UmrahTheme
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private fun doc(id: Int, title: String, person: String, c: DocCategory, pinned: Boolean = false, note: String = "") =
    DocumentEntry("$id", title, person, c, note, mimeType = MimeTypes.PDF, sizeBytes = 1, pinned = pinned, createdAt = 0, updatedAt = 0)

private val sampleDe = listOf(
    doc(1, "Bordkarte Hinflug", "Alle", DocCategory.TRAVEL, pinned = true), doc(2, "Reisepass", "Papa", DocCategory.IDENTITY),
    doc(3, "Visum", "Kind 1", DocCategory.IDENTITY), doc(4, "Hotel Mekka", "Alle", DocCategory.STAY, note = "Check-in ab 16 Uhr"),
    doc(5, "Versicherung", "Kind 2", DocCategory.INSURANCE),
)
private val sampleAr = listOf(
    doc(1, "بطاقة الصعود", "الجميع", DocCategory.TRAVEL, pinned = true), doc(2, "جواز السفر", "بابا", DocCategory.IDENTITY),
    doc(3, "تأشيرة", "الطفل 1", DocCategory.IDENTITY), doc(4, "فندق مكة", "الجميع", DocCategory.STAY),
)

private fun plan(id: String, t: String, type: EntryType, d: String, h: String = "", city: City? = null, end: String = "", endT: String = "", from: String = "", to: String = "", text: String = "", f: List<InfoField> = emptyList(), dd: List<String> = emptyList(), done: Boolean = false) =
    TripEntry(id, EntryKind.PLAN, title = t, date = d, time = h, type = type.name, city = city?.name ?: "", endDate = end, endTime = endT, from = from, to = to, text = text, fields = f, docs = dd, done = done)
private val trip = Templates.entries.map { if (it.id in setOf("tpl-docs-1", "tpl-docs-2")) it.copy(done = true) else it } + listOf(
    plan("t0", "Hilfe am Bahnhof anmelden", EntryType.TASK, "2030-04-25"),
    plan("p1", "Zug zum Flughafen", EntryType.TRAIN, "2030-05-01", "08:18", City.BAMBERG, from = "Bamberg", to = "München", endT = "10:42", text = "Gleis 1, 20 Minuten vorher da sein", f = listOf(InfoField("Wagen", "7, Plätze 31 bis 34"))),
    plan("p2", "Flug nach Dschidda", EntryType.FLIGHT, "2030-05-01", "15:10", City.MUNICH, from = "MUC", to = "JED", endT = "22:25", f = listOf(InfoField("Flugnummer", "XX 000", icon = "flight"), InfoField("Buchungscode", "ABC123", icon = "ticket"), InfoField("Hilfe am Flughafen", "", "Bestätigung fehlt noch", "wheelchair", true)), dd = listOf("1")),
    plan("p3", "Hotel Beispiel Mekka", EntryType.HOTEL, "2030-05-02", "01:00", City.MAKKAH, end = "2030-05-06", text = "Zimmer mit 4 Betten"), plan("p4", "Umrah", EntryType.MOSQUE, "2030-05-02", "10:00", City.MAKKAH, text = "Leitfaden mitnehmen"),
    plan("p5", "Zug nach Medina", EntryType.TRAIN, "2030-05-06", "14:00", City.MADINAH, from = "Mekka", to = "Medina", endT = "16:20"), plan("p6", "Rückflug", EntryType.FLIGHT, "2030-05-10", "09:40", City.BAMBERG, from = "JED", to = "MUC", endT = "13:30"),
    TripEntry("m1", EntryKind.PERSON, title = "Papa", rank = 0, fields = listOf(InfoField("Reisepass", "X0000001", "gültig bis 01.05.2034", "id"), InfoField("Visum", "6000000000", "mehrfache Einreise", "globe"), InfoField("Versicherung", "E000000000", "Tag und Nacht erreichbar", "shield"), InfoField("Allergien", "Keine bekannt", icon = "heart"), InfoField("Hausarzt", "+49 951 000000", "Praxis Beispiel", "phone"), InfoField("Blutgruppe", icon = "blood", open = true))),
    TripEntry("m2", EntryKind.PERSON, title = "Mama", rank = 1), TripEntry("m3", EntryKind.PERSON, title = "Kind 1", rank = 2), TripEntry("m4", EntryKind.PERSON, title = "Kind 2", rank = 3),
    TripEntry("i1", EntryKind.INFO, title = "Unsere Wohnung", type = "HOME", text = "Adresse, Strom, Schlüssel"), TripEntry("i2", EntryKind.INFO, title = "Internet in Saudi-Arabien", type = "PHONE", text = "eSIM und Tarife"),
    TripEntry("h1", EntryKind.INFO, title = "Impfungen Papa", type = "HEALTH", text = "Impfstoffe mit Datum", fields = listOf(InfoField("Meningokokken ACWY", "01.04.2030", icon = "syringe"), InfoField("Tetanus", "01.02.2028", icon = "syringe"))),
    TripEntry("h2", EntryKind.INFO, title = "Impfungen Kind 1", type = "HEALTH", fields = listOf(InfoField("Meningokokken ACWY", "02.04.2030", icon = "syringe"))),
    TripEntry("n1", EntryKind.NOTE, title = "Treffpunkt", text = "Vor Tor 79, bei der Uhr"), TripEntry("c1", EntryKind.CONTACT, title = "Hotel Beispiel", text = "فندق المثال، شارع المثال، مكة المكرمة", phone = "+966 12 000 0000", public = true))
class ScreensTest {
    @get:Rule val rule = createComposeRule()

    private fun shot(name: String) {
        rule.waitForIdle()
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "shots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Composable
    private fun Stage(lang: String, design: DesignId, dark: Boolean, content: @Composable () -> Unit) {
        val cfg = Configuration(LocalConfiguration.current).apply { setLocale(Locale.forLanguageTag(lang)) }
        // Der Sprachkontext ist keine Activity mehr, die Dateiauswahl der Einstellungen braucht sie aber.
        val registry = LocalContext.current as ActivityResultRegistryOwner
        CompositionLocalProvider(
            LocalActivityResultRegistryOwner provides registry,
            LocalContext provides LocalContext.current.createConfigurationContext(cfg), LocalConfiguration provides cfg,
            LocalLayoutDirection provides if (lang == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr,
        ) { UmrahTheme(design, dark) { Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { content() } } }
    }

    @Composable
    private fun Documents(docs: List<DocumentEntry>, onShow: (DocumentEntry) -> Unit = {}) =
        DocumentsScreen(docs, onShow, {}, {}, {}, {})

    @Test fun allDesigns() {
        var step by mutableStateOf(Triple("de", DesignId.MEKKA, false))
        rule.setContent { Stage(step.first, step.second, step.third) { Documents(if (step.first == "de") sampleDe else sampleAr) } }
        DesignId.entries.forEach { d ->
            listOf(false, true).forEach { dark -> step = Triple("de", d, dark); shot("docs-de-${d.name.lowercase()}-${if (dark) "dark" else "light"}") }
        }
        step = Triple("ar", DesignId.MEKKA, false); shot("docs-ar-mekka-light")
        step = Triple("ar", DesignId.LATERNEN, true); shot("docs-ar-laternen-dark")
    }

    @Test fun otherScreens() {
        var step by mutableStateOf("empty" to "de")
        rule.setContent {
            Stage(step.second, DesignId.MEKKA, false) {
                when (step.first) {
                    "empty" -> Documents(emptyList())
                    "edit" -> EditScreen("Dokument bearbeiten", EditValues("Visum", "Kind 1", DocCategory.IDENTITY), listOf("Mama", "Papa", "Kind 1"), {}, {}, waiting = 12, onSaveAll = {})
                    "settings" -> SettingsScreen(DesignId.MEKKA, {}, {}, {}, { _, _ -> }, {})
                    else -> LockScreen("Umrah", "Deine Dokumente sind gesperrt.", "Entsperren", {}, {}) {}
                }
            }
        }
        listOf("empty", "edit", "settings", "lock").forEach { step = it to "de"; shot("${it}-de") }
        listOf("empty", "settings").forEach { step = it to "ar"; shot("${it}-ar") }
    }

    @Test fun guideShowsEveryStepInBothLanguages() {
        var step by mutableStateOf<Pair<Int?, String>>(null to "de")
        rule.setContent { Stage(step.second, DesignId.MEKKA, false) { GuideScreen(step.first, RoundCounter(3), RoundCounter(1), {}, {}, {}) } }
        listOf("de", "ar").forEach { lang -> (listOf(null) + Guide.steps.indices).forEach { i -> step = i to lang; shot("guide-$lang-${i?.plus(1) ?: 0}") } }
    }

    @Test fun counterCountsToSevenAndStops() {
        var count by mutableStateOf(RoundCounter())
        rule.setContent { Stage("de", DesignId.MEKKA, false) { GuideScreen(3, count, RoundCounter(), {}, { count = it }, {}) } }
        repeat(RoundCounter.TOTAL) { rule.onNodeWithText("Runde fertig").performScrollTo().performClick() }
        assertEquals(RoundCounter(7), count)
        rule.onAllNodesWithText("Runde fertig").assertCountEquals(0)
        rule.onNodeWithText("Eine zurück").performScrollTo().performClick()
        assertEquals(RoundCounter(6), count)
    }

    private val day = LocalDate.of(2030, 5, 1)
    private val before = Instant.parse("2030-04-05T10:20:00Z")
    private val evening = Instant.parse("2030-05-03T17:10:00Z")
    private val noon = Instant.parse("2030-05-03T08:10:00Z")

    @Composable
    private fun Home(entries: List<TripEntry>, docs: List<DocumentEntry>, now: Instant, onSave: (TripEntry) -> Unit) =
        Tabs(Tab.TODAY, {}) { HomeScreen(entries, docs, now, {}, {}, onSave, {}, {}, {}, {}) {} }

    @Composable
    private fun Trip(name: String, entries: List<TripEntry>, onSave: (TripEntry) -> Unit = {}) = when (name) {
        "today" -> Home(entries, sampleDe, before, onSave)
        "today-evening" -> Home(entries, sampleDe, evening, onSave)
        "today-noon" -> Home(entries, sampleDe, noon, onSave)
        "today-empty" -> Home(Templates.entries, emptyList(), before, onSave)
        "vaccinations" -> DetailScreen(entries.first { it.id == "h1" }, sampleDe, {}, {}, {}, onSave)
        "detail" -> DetailScreen(entries.first { it.id == "p2" }, sampleDe, {}, {}, {}, onSave)
        "plan" -> Tabs(Tab.PLAN, {}) { PlanScreen(entries, day, {}, onSave) {} }
        "lists" -> Tabs(Tab.LISTS, {}) { ListsScreen(entries, {}) {} }
        "list" -> ListScreen(entries.first { it.id == "tpl-docs" }, entries, {}, onSave, {})
        "family" -> Tabs(Tab.FAMILY, {}) { FamilyScreen(entries, sampleDe, {}, {}, {}, {}, {}, {}, {}, {}) }
        "notes" -> NotesScreen(entries, {}, {}) {}
        "sos" -> EmergencyScreen(entries.of(EntryKind.CONTACT), {}, {}) {}
        "sos-locked" -> EmergencyScreen(emptyList(), {})
        "edit-plan" -> EntryEditScreen(entries.first { it.id == "p2" }, false, onSave, {}, {})
        else -> EntryEditScreen(entries.first { it.id == "c1" }, false, onSave, {}, {})
    }

    @Test fun tripScreens() {
        var step by mutableStateOf(Triple("today", "de", DesignId.MEKKA to false))
        rule.setContent { Stage(step.second, step.third.first, step.third.second) { Trip(step.first, trip) } }
        listOf("today", "today-empty", "plan", "detail", "lists", "list", "family", "notes", "sos", "sos-locked", "edit-plan", "edit-contact").forEach { step = Triple(it, "de", DesignId.MEKKA to false); shot("trip-$it-de") }
        listOf("today", "plan", "detail", "lists", "family", "sos").forEach { step = Triple(it, "ar", DesignId.MEKKA to false); shot("trip-$it-ar") }
        listOf(
            "today-evening" to (DesignId.MEDINA to true), "today" to (DesignId.FES to false), "today-noon" to (DesignId.WUESTE to false), "today" to (DesignId.LATERNEN to true),
            "today-evening" to (DesignId.MEKKA to true), "plan" to (DesignId.FES to false), "family" to (DesignId.MEDINA to false), "lists" to (DesignId.LATERNEN to true), "detail" to (DesignId.WUESTE to true),
        ).forEach { (screen, look) -> step = Triple(screen, "de", look); shot("trip-$screen-de-${look.first.name.lowercase()}-${if (look.second) "dark" else "light"}") }
    }

    /** Der Rest der langen Seiten, den ein einzelnes Bild nicht zeigt. */
    @Test fun longScreensScrolled() {
        var step by mutableStateOf("today")
        rule.setContent { Stage("de", DesignId.MEKKA, false) { Trip(step, trip) } }
        listOf("today", "family").forEach { step = it; rule.onAllNodes(hasScrollToIndexAction())[0].performTouchInput { swipeUp(durationMillis = 400) }; shot("trip-$it-de-scrolled") }
    }

    @Test fun listTicksAddsAndKeepsTemplates() {
        var entries by mutableStateOf(Templates.entries)
        rule.setContent { Stage("de", DesignId.MEKKA, false) { Trip("list", entries) { e -> entries = entries.filterNot { it.id == e.id } + e } } }
        rule.onNodeWithText("Reisepässe").performClick()
        assertEquals(true, entries.first { it.id == "tpl-docs-1" }.done)
        rule.onNodeWithText("Neuer Punkt").performTextInput("Ladekabel")
        rule.onNodeWithContentDescription("Hinzufügen").performClick()
        assertEquals("Ladekabel", entries.itemsOf("tpl-docs").last().title)
    }

    @Test fun bigCardOpensAndCloses() {
        rule.setContent { Stage("de", DesignId.MEKKA, false) { Trip("sos", trip) } }
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Groß zeigen"))
        rule.onNodeWithText("Groß zeigen").performClick()
        shot("trip-big-de")
        rule.onNodeWithText("Fertig").performClick()
        rule.onNodeWithText("911").assertIsDisplayed()
    }

    @Test fun searchFindsAndTapShows() {
        var opened: DocumentEntry? = null
        rule.setContent { Stage("de", DesignId.MEKKA, false) { Documents(sampleDe) { opened = it } } }
        rule.onNodeWithText("Suchen, z. B. Visum").performTextInput("ausweise kind")
        rule.onAllNodesWithText("Reisepass").assertCountEquals(0)
        rule.onNodeWithText("Visum").performClick()
        assertEquals("3", opened?.id)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test fun showModeRendersPdfAndExits() {
        var exits = 0
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        rule.setContent { Stage("de", DesignId.MEKKA, true) { ShowScreen(sampleDe[0], { exits++ }) { PageSource.open(app, samplePdf(), MimeTypes.PDF) } } }
        rule.waitUntilAtLeastOneExists(hasContentDescription("Bordkarte Hinflug, Seite 1 von 2"), 10_000)
        rule.onNodeWithText("Seite 1 von 2").assertIsDisplayed()
        shot("show-de")
        rule.onNodeWithText("Fertig").performClick()
        assertEquals(1, exits)
    }

    /** Dokument auf und zu, von einer gescrollten Stelle aus: Danach ist man wieder genau dort. Dasselbe nach der Sperre und nach einem anderen Reiter. */
    @Test fun closingDocumentReturnsToSamePlace() {
        val docs = (1..40).map { doc(it, "Dokument $it", "Papa", DocCategory.OTHER) }
        var s by mutableStateOf(UiState(gate = LockGate.State.OPEN, vaultReady = true, documents = docs, entries = trip))
        val vm = AppViewModel(InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application)
        rule.setContent { Stage("de", DesignId.MEKKA, false) { AppRoot(s, vm, {}, {}, {}, {}) } }
        fun tab(name: String) = rule.onNode(hasText(name) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
        tab("Dokumente").performClick()
        rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Dokument 30"))
        rule.onNodeWithText("Dokument 30").assertIsDisplayed()
        s = s.copy(gate = LockGate.State.SHOWING, showing = docs[29])
        rule.onNodeWithText("Fertig").assertIsDisplayed()
        s = s.copy(gate = LockGate.State.OPEN, showing = null)
        rule.onNodeWithText("Dokument 30").assertIsDisplayed()
        s = s.copy(gate = LockGate.State.LOCKED)
        rule.onAllNodesWithText("Dokument 30").assertCountEquals(0)
        s = s.copy(gate = LockGate.State.OPEN)
        rule.onNodeWithText("Dokument 30").assertIsDisplayed()
        tab("Listen").performClick()
        tab("Dokumente").performClick()
        rule.onNodeWithText("Dokument 30").assertIsDisplayed()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test fun vaccinationsStandWithTheirPerson() {
        rule.setContent { Stage("de", DesignId.MEKKA, false) { Trip("family", trip) } }
        fun count(text: String, n: Int) = rule.onAllNodesWithText(text).assertCountEquals(n)
        rule.onNodeWithText("Impfungen Papa").assertIsDisplayed()
        rule.onNodeWithText("2 Angaben").assertExists()
        count("Impfungen Kind 1", 0); count("Tetanus", 0)
        rule.onNode(hasText("Kind 1") and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).performClick()
        rule.waitUntilAtLeastOneExists(hasText("Impfungen Kind 1"), 5_000)
        rule.waitForIdle()
        count("Impfungen Papa", 0); count("Impfungen Kind 1", 1)
    }

    /** Vom echten Handy gemeldet: "Anzeigen" brachte nur den Untertitel, die Impfungen selbst blieben verborgen. */
    @Test fun oneTapShowsAllVaccinations() {
        rule.setContent { Stage("de", DesignId.MEKKA, false) { val reveal = remember { Reveal() }; CompositionLocalProvider(LocalReveal provides reveal) { Trip("vaccinations", trip) } } }
        val all = listOf("Impfstoffe mit Datum", "Meningokokken ACWY", "01.04.2030", "Tetanus", "01.02.2028")
        fun gone() = all.forEach { rule.onAllNodesWithText(it).assertCountEquals(0) }
        gone(); rule.onAllNodesWithText("Anzeigen").assertCountEquals(0)
        shot("vaccinations-hidden")
        rule.onNodeWithText("Alles zeigen").performClick()
        all.forEach { rule.onNodeWithText(it).assertExists() }
        shot("vaccinations-shown")
        rule.onNodeWithText("Alles verbergen").performScrollTo().performClick()
        gone()
        rule.onNodeWithContentDescription("Gesundheit anzeigen").performClick()
        all.forEach { rule.onNodeWithText(it).assertExists() }
    }

    @Test fun hiddenDocumentNotesCanBeShown() {
        val doc = doc(1, "Impfpass", "Papa", DocCategory.HEALTH, note = "Seite mit Gelbfieber")
        rule.setContent { Stage("de", DesignId.MEKKA, false) { val reveal = remember { Reveal() }; CompositionLocalProvider(LocalReveal provides reveal) { Documents(listOf(doc)) } } }
        rule.onAllNodesWithText("Seite mit Gelbfieber").assertCountEquals(0)
        rule.onNodeWithContentDescription("Impfpass anzeigen").performScrollTo().performClick()
        rule.onNodeWithText("Seite mit Gelbfieber").assertExists()
    }

    @Test fun secretsAreHiddenUntilTheEyeIsTapped() {
        val card = TripEntry("c2", EntryKind.CONTACT, title = "Gesundheit Papa", text = "Allergien: keine bekannt")
        var screen by mutableStateOf("family")
        rule.setContent {
            Stage("de", DesignId.MEKKA, false) {
                val reveal = remember { Reveal() }
                CompositionLocalProvider(LocalReveal provides reveal) {
                    if (screen == "family") Trip("family", trip) else EmergencyScreen(listOf(card), {}, if (screen == "sos") { _ -> } else null)
                }
            }
        }
        fun gone(text: String) = rule.onAllNodesWithText(text, substring = true).assertCountEquals(0)
        fun scrollTo(text: String) = rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToNode(hasText(text, substring = true))
        scrollTo("Reisepass")
        gone("X0000001"); gone("01.05.2034"); gone("Allergien"); gone("Keine bekannt"); gone("Blutgruppe")
        shot("secret-hidden")
        rule.onNodeWithContentDescription("Reisepass anzeigen").performScrollTo().performClick()
        rule.onNodeWithText("X0000001").assertExists()
        gone("6000000000")
        rule.onNodeWithContentDescription("Reisepass verbergen").performScrollTo().performClick()
        gone("X0000001")
        rule.onNodeWithText("Alles zeigen").performScrollTo().performClick()
        listOf("X0000001", "6000000000", "Allergien", "Keine bekannt", "Blutgruppe").forEach { rule.onNodeWithText(it).assertExists() }
        shot("secret-shown")
        rule.onNodeWithText("Alles verbergen").performScrollTo().performClick()
        gone("X0000001"); gone("Allergien")

        screen = "sos"
        scrollTo("Gesundheit Papa")
        gone("keine bekannt")
        rule.onNodeWithText("Anzeigen").performScrollTo().performClick()
        rule.onNodeWithText("Allergien: keine bekannt").assertExists()
        // Freigegebene Karten stehen auf dem Sperrbildschirm der App sofort lesbar da.
        screen = "sos-locked"
        rule.onNodeWithText("Verbergen").assertDoesNotExist()
        rule.onNodeWithText("Allergien: keine bekannt").assertExists()
    }
}
