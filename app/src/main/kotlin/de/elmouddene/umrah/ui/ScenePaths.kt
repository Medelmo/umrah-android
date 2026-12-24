package de.elmouddene.umrah.ui

import androidx.compose.ui.geometry.Offset

/**
 * Wege in den gerenderten Bildern, je Punkt x, y (0..1, links oben) und 1 = sichtbar oder 0 = von der Kaaba verdeckt.
 * Erzeugt mit art/guide3d aus derselben Kamera wie das Bild. Nicht von Hand aendern.
 */
internal object ScenePaths {
    val tawaf = floatArrayOf(
        0.3227f, 0.7181f, 1f, 0.3595f, 0.732f, 1f, 0.3986f, 0.7425f, 1f, 0.4393f, 0.7492f, 1f, 0.4809f, 0.7521f, 1f, 0.5227f, 0.7511f, 1f,
        0.564f, 0.7462f, 1f, 0.6041f, 0.7375f, 1f, 0.6422f, 0.7253f, 1f, 0.6778f, 0.7098f, 1f, 0.7103f, 0.6913f, 1f, 0.7394f, 0.6703f, 1f,
        0.7646f, 0.6471f, 1f, 0.7858f, 0.6222f, 1f, 0.8028f, 0.5961f, 1f, 0.8157f, 0.5692f, 1f, 0.8243f, 0.5418f, 1f, 0.8289f, 0.5144f, 1f,
        0.8295f, 0.4873f, 1f, 0.8264f, 0.4608f, 1f, 0.8198f, 0.4351f, 1f, 0.8099f, 0.4105f, 1f, 0.7971f, 0.3871f, 1f, 0.7815f, 0.3653f, 1f,
        0.7635f, 0.3449f, 1f, 0.7432f, 0.3263f, 1f, 0.7211f, 0.3093f, 1f, 0.6972f, 0.2943f, 1f, 0.6718f, 0.281f, 1f, 0.6452f, 0.2697f, 1f,
        0.6176f, 0.2603f, 0f, 0.5892f, 0.2529f, 0f, 0.5601f, 0.2475f, 0f, 0.5306f, 0.244f, 0f, 0.5009f, 0.2425f, 0f, 0.4711f, 0.2431f, 0f,
        0.4414f, 0.2456f, 0f, 0.4121f, 0.25f, 0f, 0.3833f, 0.2565f, 0f, 0.3551f, 0.2649f, 0f, 0.3279f, 0.2753f, 1f, 0.3018f, 0.2876f, 1f,
        0.2771f, 0.3018f, 1f, 0.2539f, 0.3178f, 1f, 0.2325f, 0.3356f, 1f, 0.2131f, 0.3552f, 1f, 0.1961f, 0.3763f, 1f, 0.1817f, 0.399f, 1f,
        0.1701f, 0.423f, 1f, 0.1616f, 0.4482f, 1f, 0.1565f, 0.4743f, 1f, 0.1551f, 0.5012f, 1f, 0.1574f, 0.5285f, 1f, 0.1638f, 0.5559f, 1f,
        0.1743f, 0.5831f, 1f, 0.189f, 0.6097f, 1f, 0.2079f, 0.6352f, 1f, 0.231f, 0.6592f, 1f, 0.258f, 0.6814f, 1f, 0.2887f, 0.7011f, 1f,
        0.3227f, 0.7181f, 1f,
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
    val tawafMarks = listOf(Offset(0.406f, 0.5301f), Offset(0.4803f, 0.4617f), Offset(0.7426f, 0.367f), Offset(0.3496f, 0.3526f), Offset(0.5792f, 0.5856f))

    /** Safa, gruener Bereich, Marwa. */
    val saiMarks = listOf(Offset(0.1702f, 0.3142f), Offset(0.3994f, 0.3263f), Offset(0.8014f, 0.2183f))
}
