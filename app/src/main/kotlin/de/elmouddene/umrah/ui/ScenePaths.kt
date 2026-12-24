package de.elmouddene.umrah.ui

import androidx.compose.ui.geometry.Offset

/**
 * Wege in den gerenderten Bildern, je Punkt x, y (0..1, links oben) und 1 = sichtbar oder 0 = von der Kaaba verdeckt.
 * Erzeugt mit art/guide3d/paths.py aus derselben Kamera wie das Bild. Nicht von Hand aendern.
 */
internal object ScenePaths {
    val tawaf = floatArrayOf(
        0.332f, 0.7067f, 1f, 0.3669f, 0.7198f, 1f, 0.4039f, 0.7297f, 1f, 0.4425f, 0.7361f, 1f, 0.4819f, 0.7389f, 1f, 0.5215f, 0.7379f, 1f,
        0.5607f, 0.7333f, 1f, 0.5986f, 0.725f, 1f, 0.6347f, 0.7134f, 1f, 0.6684f, 0.6987f, 1f, 0.6992f, 0.6812f, 1f, 0.7268f, 0.6613f, 1f,
        0.7507f, 0.6394f, 1f, 0.7708f, 0.6158f, 1f, 0.7869f, 0.5911f, 1f, 0.7991f, 0.5656f, 1f, 0.8072f, 0.5396f, 1f, 0.8116f, 0.5137f, 1f,
        0.8121f, 0.488f, 1f, 0.8092f, 0.4628f, 1f, 0.803f, 0.4385f, 1f, 0.7936f, 0.4152f, 1f, 0.7815f, 0.3931f, 1f, 0.7667f, 0.3723f, 1f,
        0.7496f, 0.3531f, 1f, 0.7304f, 0.3354f, 1f, 0.7094f, 0.3194f, 1f, 0.6868f, 0.3051f, 1f, 0.6628f, 0.2926f, 1f, 0.6376f, 0.2818f, 1f,
        0.6114f, 0.273f, 0f, 0.5845f, 0.2659f, 0f, 0.557f, 0.2608f, 0f, 0.529f, 0.2575f, 0f, 0.5008f, 0.2561f, 0f, 0.4726f, 0.2566f, 0f,
        0.4445f, 0.2589f, 0f, 0.4167f, 0.2632f, 0f, 0.3894f, 0.2693f, 0f, 0.3628f, 0.2773f, 0f, 0.337f, 0.2871f, 1f, 0.3122f, 0.2988f, 1f,
        0.2888f, 0.3122f, 1f, 0.2668f, 0.3274f, 1f, 0.2465f, 0.3443f, 1f, 0.2282f, 0.3628f, 1f, 0.2121f, 0.3828f, 1f, 0.1984f, 0.4043f, 1f,
        0.1875f, 0.427f, 1f, 0.1794f, 0.4509f, 1f, 0.1746f, 0.4757f, 1f, 0.1732f, 0.5011f, 1f, 0.1754f, 0.527f, 1f, 0.1815f, 0.553f, 1f,
        0.1914f, 0.5787f, 1f, 0.2054f, 0.6039f, 1f, 0.2233f, 0.6281f, 1f, 0.2451f, 0.6509f, 1f, 0.2707f, 0.6718f, 1f, 0.2998f, 0.6905f, 1f,
        0.332f, 0.7067f, 1f,
    )
    val saiOut = floatArrayOf(
        0.2859f, 0.6248f, 1f, 0.3082f, 0.6192f, 1f, 0.3304f, 0.6138f, 1f, 0.3524f, 0.6081f, 1f, 0.3744f, 0.6027f, 1f, 0.3963f, 0.5973f, 1f,
        0.4181f, 0.5916f, 1f, 0.4398f, 0.5864f, 1f, 0.4614f, 0.5809f, 1f, 0.4829f, 0.5755f, 0f, 0.5043f, 0.5702f, 1f, 0.5256f, 0.5648f, 1f,
        0.5468f, 0.5595f, 1f, 0.5679f, 0.5543f, 1f, 0.589f, 0.549f, 1f, 0.6099f, 0.5437f, 1f, 0.6308f, 0.5386f, 1f, 0.6515f, 0.5333f, 1f,
        0.6722f, 0.5282f, 1f, 0.6928f, 0.523f, 1f, 0.7133f, 0.5179f, 1f,
    )
    val saiBack = floatArrayOf(
        0.6922f, 0.4242f, 1f, 0.6725f, 0.429f, 1f, 0.6527f, 0.4337f, 1f, 0.6328f, 0.4385f, 1f, 0.6128f, 0.4432f, 1f, 0.5928f, 0.4482f, 1f,
        0.5726f, 0.4529f, 1f, 0.5524f, 0.4579f, 1f, 0.5321f, 0.4626f, 1f, 0.5117f, 0.4675f, 1f, 0.4912f, 0.4725f, 1f, 0.4706f, 0.4774f, 1f,
        0.45f, 0.4823f, 1f, 0.4292f, 0.4873f, 1f, 0.4084f, 0.4924f, 1f, 0.3875f, 0.4973f, 1f, 0.3664f, 0.5024f, 1f, 0.3453f, 0.5075f, 0f,
        0.3241f, 0.5124f, 1f, 0.3029f, 0.5175f, 1f, 0.2815f, 0.5228f, 1f,
    )

    /** Schwarzer Stein, Tuer, Hijr Ismail, jemenitische Ecke, Maqam Ibrahim. */
    val tawafMarks = listOf(Offset(0.411f, 0.5285f), Offset(0.4813f, 0.4637f), Offset(0.7298f, 0.374f), Offset(0.3575f, 0.3604f), Offset(0.575f, 0.5811f))

    /** Safa, gruener Bereich, Marwa. */
    val saiMarks = listOf(Offset(0.1702f, 0.3142f), Offset(0.3994f, 0.3263f), Offset(0.8014f, 0.2183f))
}
