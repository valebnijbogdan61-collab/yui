package com.bohdan.horror

object ChaseData {
    const val LAB_DOOR_X = 232f
    val fences = floatArrayOf(70f, 115f, 170f, 215f)
    val solids = arrayOf(
        floatArrayOf(84.0f, -12.5f, 88.0f, -5.5f),
        floatArrayOf(186.0f, -13.0f, 190.0f, -6.0f),
        floatArrayOf(126.0f, -4.5f, 130.0f, -0.4f),
        floatArrayOf(200.0f, -4.5f, 204.0f, -0.4f),
        floatArrayOf(144.0f, -10.5f, 148.5f, -8.3f),
        floatArrayOf(232.0f, -17.0f, 262.0f, -1.0f)
    )
    val lanes = arrayOf(
        floatArrayOf(78.0f, 94.0f, -3.0f),
        floatArrayOf(120.0f, 136.0f, -9.0f),
        floatArrayOf(140.0f, 153.0f, -4.0f),
        floatArrayOf(180.0f, 196.0f, -3.0f),
        floatArrayOf(196.0f, 212.0f, -9.0f)
    )
}
