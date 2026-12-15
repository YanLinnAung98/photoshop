package com.yan.shwephoto

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

// ---------------------------------------------------------------------------
// Basic PSD (Photoshop) import/export — honest limits:
// Export writes a valid PSD v1: header, composite image data, and layer
// records with raw (uncompressed) RGBA channel data, blend key, opacity,
// visibility and layer names. Text/shape/adjustment/group layers are
// rasterised. Masks/effects are baked into the raster. This is NOT full
// Photoshop compatibility (no text layers, smart objects, adjustment layers).
// Import parses header + layer records (raw or RLE channels) best-effort and
// falls back to the composite image with a clear message.
// ---------------------------------------------------------------------------

private fun blendKey(blend: Blend): String = when (blend) {
    Blend.NORMAL -> "norm"; Blend.MULTIPLY -> "mul "; Blend.SCREEN -> "scrn"
    Blend.OVERLAY -> "over"; Blend.SOFT_LIGHT -> "sLit"
    Blend.DARKEN -> "dark"; Blend.LIGHTEN -> "lite"
}

private fun blendFromKey(key: String): Blend = when (key) {
    "mul " -> Blend.MULTIPLY; "scrn" -> Blend.SCREEN; "over" -> Blend.OVERLAY
    "sLit" -> Blend.SOFT_LIGHT; "dark" -> Blend.DARKEN; "lite" -> Blend.LIGHTEN
    else -> Blend.NORMAL
}

/** Rasterise one layer alone (with mask/effects/transform) at document size. */
private fun rasteriseLayer(doc: Document, layer: Layer): Bitmap {
    val single = Document(
        name = doc.name, width = doc.width, height = doc.height,
        layers = mutableListOf(layer.deepCopy().apply {
            visible = true; opacity = 100; fill = 100; blend = Blend.NORMAL
            groupId = null
        }),
        selectedId = layer.id
    )
    return single.composite()
}

fun writePsdBytes(doc: Document): ByteArray {
    val w = doc.width; val h = doc.height
    val exportLayers = doc.layers.filter {
        it.type != LayerType.GROUP && it.type != LayerType.ADJUSTMENT
    }
    // Rasterise each layer and crop to its content bounds.
    data class PsdLayer(
        val name: String, val top: Int, val left: Int,
        val bmp: Bitmap, val opacity: Int, val visible: Boolean, val blend: Blend
    )
    val psdLayers = exportLayers.map { layer ->
        val full = rasteriseLayer(doc, layer)
        val b = layer.bounds(w, h)
        val left = max(0, b.left.toInt()); val top = max(0, b.top.toInt())
        val right = min(w, max(left + 1, b.right.toInt()))
        val bottom = min(h, max(top + 1, b.bottom.toInt()))
        val cropped = Bitmap.createBitmap(full, left, top, right - left, bottom - top)
        if (cropped !== full) full.recycle()
        PsdLayer(layer.name, top, left, cropped, layer.opacity, layer.visible, layer.blend)
    }
    val composite = doc.composite()

    // Build layer info section.
    val layerInfo = ByteArrayOutputStream()
    val li = DataOutputStream(layerInfo)
    li.writeShort(psdLayers.size)
    for (pl in psdLayers) {
        li.writeInt(pl.top); li.writeInt(pl.left)
        li.writeInt(pl.top + pl.bmp.height); li.writeInt(pl.left + pl.bmp.width)
        li.writeShort(4) // channels: alpha, R, G, B
        val channelBytes = pl.bmp.width * pl.bmp.height
        for (id in intArrayOf(-1, 0, 1, 2)) {
            li.writeShort(id)
            li.writeInt(2 + channelBytes) // compression field + raw data
        }
        li.writeBytes("8BIM")
        li.writeBytes(blendKey(pl.blend))
        li.writeByte((pl.opacity.coerceIn(0, 100) * 255 / 100))
        li.writeByte(0) // clipping
        li.writeByte(if (pl.visible) 0 else 2) // flags: bit1 = hidden
        li.writeByte(0) // filler
        // Extra data: mask(0) + blending ranges(0) + Pascal name padded to 4
        val nameBytes = pl.name.toByteArray(Charsets.UTF_8).copyOf(min(63, pl.name.toByteArray(Charsets.UTF_8).size))
        val nameField = 1 + nameBytes.size
        val namePadded = ((nameField + 3) / 4) * 4
        li.writeInt(4 + 4 + namePadded)
        li.writeInt(0) // layer mask data length
        li.writeInt(0) // blending ranges length
        li.writeByte(nameBytes.size)
        li.write(nameBytes)
        repeat(namePadded - nameField) { li.writeByte(0) }
    }
    // Channel image data (raw, planar)
    for (pl in psdLayers) {
        val pixels = IntArray(pl.bmp.width * pl.bmp.height)
        pl.bmp.getPixels(pixels, 0, pl.bmp.width, 0, 0, pl.bmp.width, pl.bmp.height)
        for (ch in 0..3) {
            li.writeShort(0) // raw compression
            val buf = ByteArray(pixels.size)
            for (i in pixels.indices) {
                buf[i] = when (ch) {
                    0 -> Color.alpha(pixels[i]).toByte()
                    1 -> Color.red(pixels[i]).toByte()
                    2 -> Color.green(pixels[i]).toByte()
                    else -> Color.blue(pixels[i]).toByte()
                }
            }
            li.write(buf)
        }
    }
    li.flush()
    var layerInfoBytes = layerInfo.toByteArray()
    if (layerInfoBytes.size % 2 != 0) layerInfoBytes += byteArrayOf(0)

    // Layer and mask information section
    val lmi = ByteArrayOutputStream()
    val lm = DataOutputStream(lmi)
    lm.writeInt(layerInfoBytes.size)
    lm.write(layerInfoBytes)
    lm.writeInt(0) // global layer mask info length
    lm.flush()
    var lmiBytes = lmi.toByteArray()
    if (lmiBytes.size % 2 != 0) lmiBytes += byteArrayOf(0)

    val out = ByteArrayOutputStream()
    val d = DataOutputStream(out)
    // Header (26 bytes)
    d.writeBytes("8BPS")
    d.writeShort(1) // version
    repeat(6) { d.writeByte(0) } // reserved
    d.writeShort(3) // channels
    d.writeInt(h)
    d.writeInt(w)
    d.writeShort(8) // depth
    d.writeShort(3) // colour mode RGB
    d.writeInt(0) // colour mode data length
    d.writeInt(0) // image resources length
    d.writeInt(lmiBytes.size)
    d.write(lmiBytes)
    // Composite image data (raw planar RGB)
    d.writeShort(0)
    val compPixels = IntArray(w * h)
    composite.getPixels(compPixels, 0, w, 0, 0, w, h)
    for (ch in 0..2) {
        val buf = ByteArray(compPixels.size)
        for (i in compPixels.indices) {
            buf[i] = when (ch) {
                0 -> Color.red(compPixels[i]).toByte()
                1 -> Color.green(compPixels[i]).toByte()
                else -> Color.blue(compPixels[i]).toByte()
            }
        }
        d.write(buf)
    }
    d.flush()
    psdLayers.forEach { it.bmp.recycle() }
    composite.recycle()
    return out.toByteArray()
}

/** Save PSD to Downloads/ShwePhotoPro (API 29+) or cache; returns display name/path. */
fun exportPsd(context: Context, doc: Document): String? {
    return try {
        val bytes = writePsdBytes(doc)
        val safe = doc.name.ifBlank { "shwephoto" }
            .replace(Regex("[^A-Za-z0-9 _-]"), "").ifBlank { "shwephoto" }
        val fileName = "$safe-${System.currentTimeMillis() / 1000}.psd"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "image/vnd.adobe.photoshop")
                put(
                    MediaStore.Downloads.RELATIVE_PATH,
                    Environment.DIRECTORY_DOWNLOADS + "/ShwePhotoPro"
                )
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI, values
            ) ?: return null
            context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } ?: return null
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
            "Downloads/ShwePhotoPro/$fileName"
        } else {
            val dir = File(context.getExternalFilesDir(null), "ShwePhotoPro").apply { mkdirs() }
            val f = File(dir, fileName)
            FileOutputStream(f).use { it.write(bytes) }
            f.absolutePath
        }
    } catch (_: Exception) {
        null
    } catch (_: OutOfMemoryError) {
        null
    }
}

// ---------------------------------------------------------------------------
// PSD import (best-effort)
// ---------------------------------------------------------------------------

private class Reader(val bytes: ByteArray) {
    var pos = 0
    fun u8(): Int = if (pos < bytes.size) bytes[pos++].toInt() and 0xFF else 0
    fun i16(): Int {
        val v = (u8() shl 8) or u8()
        return if (v >= 32768) v - 65536 else v
    }
    fun u16(): Int = (u8() shl 8) or u8()
    fun i32(): Int = (u8() shl 24) or (u8() shl 16) or (u8() shl 8) or u8()
    fun bytes(n: Int): ByteArray {
        val end = min(bytes.size, pos + n)
        val out = bytes.copyOfRange(pos, end)
        pos += n
        return out
    }
    fun skip(n: Int) { pos += n }
    fun str(n: Int): String = String(bytes(n), Charsets.UTF_8)
}

/** Decode one channel: raw or RLE (PackBits). Returns w*h bytes or null. */
private fun readChannel(r: Reader, w: Int, h: Int, dataLength: Int): ByteArray? {
    val start = r.pos
    val compression = r.u16()
    val out = ByteArray(w * h)
    when (compression) {
        0 -> {
            val raw = r.bytes(w * h)
            raw.copyInto(out, 0, 0, min(raw.size, out.size))
        }
        1 -> {
            // Row byte counts (2 bytes per row), then PackBits rows.
            val counts = IntArray(h) { r.u16() }
            for (y in 0 until h) {
                var x = 0
                var remaining = counts[y]
                while (remaining > 0 && x < w) {
                    val header = r.u8().toByte().toInt()
                    remaining--
                    when {
                        header >= 0 -> {
                            val n = min(header + 1, w - x)
                            val raw = r.bytes(header + 1)
                            raw.copyInto(out, y * w + x, 0, min(n, raw.size))
                            x += header + 1
                            remaining -= header + 1
                        }
                        header >= -127 -> {
                            val n = -header + 1
                            val v = r.u8().toByte()
                            remaining--
                            for (k in 0 until min(n, w - x)) out[y * w + x + k] = v
                            x += n
                        }
                        else -> { /* -128: no-op */ }
                    }
                }
                if (remaining > 0) r.skip(remaining)
            }
        }
        else -> return null
    }
    // Skip any unread bytes of this channel record.
    val consumed = r.pos - start
    if (consumed < dataLength) r.skip(dataLength - consumed)
    return out
}

/**
 * Parse a PSD. Returns document + message, or null + reason.
 * Layered when possible; composite-only fallback is reported in the message.
 */
fun importPsd(bytes: ByteArray, name: String): Pair<Document?, String> {
    return try {
        val r = Reader(bytes)
        if (r.str(4) != "8BPS") return null to "PSD file မဟုတ်ပါ"
        val version = r.u16()
        if (version != 1) return null to "PSD version $version (PSB) မထောက်ပံ့သေးပါ"
        r.skip(6)
        val channels = r.u16()
        val height = r.i32(); val width = r.i32()
        val depth = r.u16(); val colourMode = r.u16()
        if (width <= 0 || height <= 0 || width > 30000 || height > 30000) {
            return null to "PSD အရွယ်အစား မမှန်ပါ"
        }
        if (depth != 8 || colourMode != 3) {
            return null to "8-bit RGB PSD သာ ထောက်ပံ့ပါတယ် (depth=$depth, mode=$colourMode)"
        }
        val scale = if (max(width, height) > MAX_DOC_DIMENSION)
            MAX_DOC_DIMENSION.toFloat() / max(width, height) else 1f
        val docW = max(16, (width * scale).toInt())
        val docH = max(16, (height * scale).toInt())

        r.skip(r.i32()) // colour mode data
        r.skip(r.i32()) // image resources
        val lmiLength = r.i32()
        val lmiEnd = r.pos + lmiLength

        var layers: MutableList<Layer>? = null
        var layerNote = ""
        try {
            val layerInfoLength = r.i32()
            val layerInfoEnd = r.pos + layerInfoLength
            var count = r.i16()
            if (count < 0) count = -count
            data class Rec(
                val top: Int, val left: Int, val bottom: Int, val right: Int,
                val channels: List<Pair<Int, Int>>, val blend: Blend,
                val opacity: Int, val visible: Boolean, val name: String
            )
            val records = mutableListOf<Rec>()
            repeat(count) {
                val top = r.i32(); val left = r.i32()
                val bottom = r.i32(); val right = r.i32()
                val chCount = r.u16()
                val chs = mutableListOf<Pair<Int, Int>>()
                repeat(chCount) {
                    val id = r.i16(); val len = r.i32()
                    chs.add(id to len)
                }
                r.skip(4) // 8BIM
                val key = r.str(4)
                val opacity = r.u8()
                r.u8() // clipping
                val flags = r.u8()
                r.u8() // filler
                val extraLength = r.i32()
                val extraEnd = r.pos + extraLength
                r.skip(r.i32()) // layer mask data
                r.skip(r.i32()) // blending ranges
                val nameLen = r.u8()
                val layerName = if (nameLen > 0) r.str(nameLen) else "Layer"
                val nameField = 1 + nameLen
                r.skip(((nameField + 3) / 4) * 4 - nameField)
                r.pos = extraEnd
                records.add(
                    Rec(
                        top, left, bottom, right, chs, blendFromKey(key),
                        (opacity * 100 / 255).coerceIn(0, 100),
                        (flags and 2) == 0, layerName.ifBlank { "Layer" }
                    )
                )
            }
            val built = mutableListOf<Layer>()
            for (rec in records) {
                val lw = max(1, rec.right - rec.left)
                val lh = max(1, rec.bottom - rec.top)
                var alpha: ByteArray? = null
                var red: ByteArray? = null
                var green: ByteArray? = null
                var blue: ByteArray? = null
                for ((id, len) in rec.channels) {
                    val data = readChannel(r, lw, lh, len)
                    when (id) {
                        -1 -> alpha = data
                        0 -> red = data
                        1 -> green = data
                        2 -> blue = data
                    }
                }
                if (red == null && green == null && blue == null) continue
                val pixels = IntArray(lw * lh)
                for (i in pixels.indices) {
                    pixels[i] = Color.argb(
                        alpha?.get(i)?.toInt()?.and(0xFF) ?: 255,
                        red?.get(i)?.toInt()?.and(0xFF) ?: 0,
                        green?.get(i)?.toInt()?.and(0xFF) ?: 0,
                        blue?.get(i)?.toInt()?.and(0xFF) ?: 0
                    )
                }
                var bmp = Bitmap.createBitmap(lw, lh, Bitmap.Config.ARGB_8888)
                bmp.setPixels(pixels, 0, lw, 0, 0, lw, lh)
                var ox = rec.left * scale; var oy = rec.top * scale
                if (scale < 1f) {
                    val scaled = Bitmap.createScaledBitmap(
                        bmp, max(1, (lw * scale).toInt()), max(1, (lh * scale).toInt()), true
                    )
                    if (scaled !== bmp) bmp.recycle()
                    bmp = scaled
                }
                built.add(
                    Layer(
                        name = rec.name, type = LayerType.IMAGE, bitmap = bmp,
                        offsetX = ox, offsetY = oy, visible = rec.visible,
                        opacity = rec.opacity, blend = rec.blend
                    )
                )
            }
            if (built.isNotEmpty()) layers = built
            r.pos = max(r.pos, layerInfoEnd)
        } catch (e: Exception) {
            layerNote = "Layer တွေ ဖတ်မရလို့ composite ပုံပဲ ဖွင့်ထားပါတယ်"
            layers = null
        }
        r.pos = lmiEnd

        if (layers != null) {
            val doc = Document(
                name = name, width = docW, height = docH, layers = layers,
                selectedId = layers.last().id
            )
            return doc to "PSD layer ${layers.size} ခုနဲ့ ဖွင့်ပြီးပါပြီ" +
                if (scale < 1f) " (အရွယ် $docW×$docH သို့ လျှော့ထားပါတယ်)" else ""
        }

        // Composite fallback
        val compression = r.u16()
        val planeSize = width * height
        val planes = mutableListOf<ByteArray>()
        if (compression == 0) {
            repeat(max(3, channels)) { planes.add(r.bytes(planeSize)) }
        } else if (compression == 1) {
            // RLE: row counts for all channels first, then channel data.
            val counts = IntArray(channels * height) { r.u16() }
            for (ch in 0 until channels) {
                val plane = ByteArray(planeSize)
                for (y in 0 until height) {
                    var x = 0
                    var remaining = counts[ch * height + y]
                    while (remaining > 0 && x < width) {
                        val header = r.u8().toByte().toInt()
                        remaining--
                        when {
                            header >= 0 -> {
                                val raw = r.bytes(header + 1)
                                raw.copyInto(plane, y * width + x, 0, min(header + 1, width - x))
                                x += header + 1; remaining -= header + 1
                            }
                            header >= -127 -> {
                                val n = -header + 1
                                val v = r.u8().toByte(); remaining--
                                for (k in 0 until min(n, width - x)) plane[y * width + x + k] = v
                                x += n
                            }
                            else -> {}
                        }
                    }
                    if (remaining > 0) r.skip(remaining)
                }
                planes.add(plane)
            }
        } else {
            return null to "PSD compression $compression မထောက်ပံ့ပါ"
        }
        if (planes.size < 3) return null to "PSD composite ဖတ်မရပါ"
        val pixels = IntArray(planeSize)
        for (i in pixels.indices) {
            pixels[i] = Color.rgb(
                planes[0][i].toInt() and 0xFF,
                planes[1][i].toInt() and 0xFF,
                planes[2][i].toInt() and 0xFF
            )
        }
        var bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, width, 0, 0, width, height)
        if (scale < 1f) {
            val scaled = Bitmap.createScaledBitmap(bmp, docW, docH, true)
            if (scaled !== bmp) bmp.recycle()
            bmp = scaled
        }
        val layer = Layer(name = "Background", type = LayerType.IMAGE, bitmap = bmp, locked = true)
        val doc = Document(
            name = name, width = docW, height = docH,
            layers = mutableListOf(layer), selectedId = layer.id
        )
        doc to (layerNote.ifEmpty { "PSD composite ပုံအဖြစ် ဖွင့်ပြီးပါပြီ" })
    } catch (e: Exception) {
        null to "PSD ဖွင့်လို့ မရပါ: ${e.message ?: "unknown error"}"
    } catch (_: OutOfMemoryError) {
        null to "PSD ကြီးလွန်းလို့ memory မလောက်ပါ"
    }
}
