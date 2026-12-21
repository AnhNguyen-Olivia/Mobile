package com.example.vgumapnavi

data class CalibrationPoint(
    val lat: Double,
    val lon: Double,
    val pixelX: Float,
    val pixelY: Float
)

data class NormalizedPos(val u: Float, val v: Float) {
    val isInsideMap: Boolean get() = u in 0f..1f && v in 0f..1f
}

class CampusMapCalibrator(
    private val imageWidth: Float,
    private val imageHeight: Float,
    p1: CalibrationPoint,
    p2: CalibrationPoint,
    p3: CalibrationPoint
) {
    private val a1: Double; private val b1: Double; private val c1: Double
    private val a2: Double; private val b2: Double; private val c2: Double

    init {
        val det = det3(
            p1.lat, p1.lon, 1.0,
            p2.lat, p2.lon, 1.0,
            p3.lat, p3.lon, 1.0
        )
        require(det != 0.0) { "Calibration points must not be collinear." }

        a1 = det3(p1.pixelX.toDouble(), p1.lon, 1.0, p2.pixelX.toDouble(), p2.lon, 1.0, p3.pixelX.toDouble(), p3.lon, 1.0) / det
        b1 = det3(p1.lat, p1.pixelX.toDouble(), 1.0, p2.lat, p2.pixelX.toDouble(), 1.0, p3.lat, p3.pixelX.toDouble(), 1.0) / det
        c1 = det3(p1.lat, p1.lon, p1.pixelX.toDouble(), p2.lat, p2.lon, p2.pixelX.toDouble(), p3.lat, p3.lon, p3.pixelX.toDouble()) / det

        a2 = det3(p1.pixelY.toDouble(), p1.lon, 1.0, p2.pixelY.toDouble(), p2.lon, 1.0, p3.pixelY.toDouble(), p3.lon, 1.0) / det
        b2 = det3(p1.lat, p1.pixelY.toDouble(), 1.0, p2.lat, p2.pixelY.toDouble(), 1.0, p3.lat, p3.pixelY.toDouble(), 1.0) / det
        c2 = det3(p1.lat, p1.lon, p1.pixelY.toDouble(), p2.lat, p2.lon, p2.pixelY.toDouble(), p3.lat, p3.lon, p3.pixelY.toDouble()) / det
    }

    fun gpsToNormalized(lat: Double, lon: Double): NormalizedPos {
        val px = a1 * lat + b1 * lon + c1
        val py = a2 * lat + b2 * lon + c2
        return NormalizedPos(
            u = (px / imageWidth).toFloat(),
            v = (py / imageHeight).toFloat()
        )
    }

    private fun det3(
        m00: Double, m01: Double, m02: Double,
        m10: Double, m11: Double, m12: Double,
        m20: Double, m21: Double, m22: Double
    ): Double =
        m00 * (m11 * m22 - m12 * m21) -
                m01 * (m10 * m22 - m12 * m20) +
                m02 * (m10 * m21 - m11 * m20)

    companion object {
        // Approximate starting calibration for VGU-Campus-Map-1536x1087.jpg
        fun vguDefault() = CampusMapCalibrator(
            imageWidth = 1536f,
            imageHeight = 1087f,
            p1 = CalibrationPoint(11.1095532, 106.6130474, 950f, 740f), // Main Gate
            p2 = CalibrationPoint(11.1106601, 106.6174616, 340f, 725f), // Exhibition Hall (2)
            p3 = CalibrationPoint(11.1051294, 106.6165323, 750f, 165f)  // Solar Field (13)
        )
    }
}