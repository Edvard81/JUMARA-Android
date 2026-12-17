package ai.jumara.app

import io.jhdf.HdfFile
import io.jhdf.api.Group
import org.junit.Assert.assertTrue
import org.junit.Test
import org.locationtech.proj4j.CRSFactory
import org.locationtech.proj4j.CoordinateTransformFactory
import org.locationtech.proj4j.ProjCoordinate
import java.io.File

class OperaHdf5ReaderTest {
    @Test
    fun readsRealOperaRasterAndProjectsVojvodinaIntoItsGrid() {
        val path = System.getenv("OPERA_SAMPLE_H5") ?: "radar-probe/opera-sample.h5"
        val sample = File(path)
        assertTrue("The live OPERA HDF5 sample was not downloaded: $path", sample.isFile && sample.length() > 1024L)

        HdfFile(sample).use { hdf ->
            val raster = hdf.getDatasetByPath("/dataset1/data1/data")
            val dimensions = raster.dimensions
            assertTrue("Expected a two-dimensional radar raster", dimensions.size == 2)
            val height = dimensions[0]
            val width = dimensions[1]
            assertTrue("Unexpectedly small OPERA raster: ${dimensions.contentToString()}", width > 1000 && height > 1000)

            val data = raster.getDataFlat()
            assertTrue("OPERA raster values were not decoded as a numeric array", data is DoubleArray)
            val values = data as DoubleArray
            val validCount = values.count { it.isFinite() && it > -1000.0 }
            assertTrue("The HDF5 raster contains no valid measurement pixels", validCount > 0)

            val measurement = hdf.getByPath("/dataset1/data1/what") as? Group
                ?: throw AssertionError("Missing ODIM measurement metadata")
            val quantity = attributeString(measurement, "quantity")
            assertTrue("Expected RATE (mm/h), got quantity=$quantity", quantity.equals("RATE", ignoreCase = true))
            val positiveRainPixels = values.count { it.isFinite() && it >= 0.1 && it < 300.0 }
            assertTrue("The RATE raster contains no plausible positive rain-rate pixels", positiveRainPixels > 0)

            val where = hdf.getByPath("/where") as? Group
                ?: throw AssertionError("Missing ODIM /where group")
            val projection = attributeString(where, "projdef")
            val ulLon = attributeNumber(where, "UL_lon")
            val ulLat = attributeNumber(where, "UL_lat")
            val xScale = attributeNumber(where, "xscale")
            val yScale = attributeNumber(where, "yscale")
            assertTrue("Missing OPERA projection definition", projection.contains("+proj=laea"))
            assertTrue("Invalid OPERA pixel scale", xScale > 0.0 && yScale > 0.0)

            val factory = CRSFactory()
            val geographic = factory.createFromParameters("WGS84", "+proj=longlat +datum=WGS84 +no_defs")
            val opera = factory.createFromParameters("OPERA", projection)
            val transform = CoordinateTransformFactory().createTransform(geographic, opera)
            val upperLeft = transform.transform(ProjCoordinate(ulLon, ulLat), ProjCoordinate())
            val vojvodina = transform.transform(ProjCoordinate(19.8, 45.8), ProjCoordinate())
            val pixelX = (vojvodina.x - upperLeft.x) / xScale
            val pixelY = (upperLeft.y - vojvodina.y) / yScale
            assertTrue("Vojvodina longitude did not map inside the OPERA raster: x=$pixelX", pixelX >= 0.0 && pixelX < width)
            assertTrue("Vojvodina latitude did not map inside the OPERA raster: y=$pixelY", pixelY >= 0.0 && pixelY < height)
        }
    }

    private fun attributeNumber(group: Group, name: String): Double {
        val data = group.getAttribute(name)?.data ?: throw AssertionError("Missing ODIM attribute $name")
        if (data is Number) return data.toDouble()
        if (data.javaClass.isArray && java.lang.reflect.Array.getLength(data) > 0) {
            return (java.lang.reflect.Array.get(data, 0) as? Number)?.toDouble()
                ?: throw AssertionError("ODIM attribute $name is not numeric")
        }
        throw AssertionError("ODIM attribute $name is not numeric")
    }

    private fun attributeString(group: Group, name: String): String {
        val data = group.getAttribute(name)?.data ?: throw AssertionError("Missing ODIM attribute $name")
        return when (data) {
            is String -> data
            is ByteArray -> data.toString(Charsets.UTF_8).trimEnd('\u0000')
            else -> data.toString()
        }
    }
}
