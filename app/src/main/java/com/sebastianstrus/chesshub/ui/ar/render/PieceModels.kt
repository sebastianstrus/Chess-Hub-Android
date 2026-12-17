package com.sebastianstrus.chesshub.ui.ar.render

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.sebastianstrus.chesshub.chess.PieceColor
import com.sebastianstrus.chesshub.chess.PieceKind
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** The surface of a piece: its colour, how rough it is and its finest details. */
internal class SurfaceImages(val color: Bitmap, val roughness: Bitmap, val normals: Bitmap)

/** The 3D pieces. Reading them takes a moment, so it is done apart from the drawing. */
internal class PieceModels(
    val shapes: Map<PieceKind, MeshData>,
    val surfaces: Map<PieceColor, SurfaceImages>,
) {
    companion object {
        fun read(assets: AssetManager): PieceModels {
            fun image(name: String) = assets.open("models/$name.jpg").use { BitmapFactory.decodeStream(it) }
            return PieceModels(
                shapes = PieceKind.entries.associateWith { kind ->
                    GlbFile.read(assets.open("models/${kind.name.lowercase()}.glb").use { it.readBytes() })
                },
                surfaces = PieceColor.entries.associateWith { color ->
                    val name = color.name.lowercase()
                    SurfaceImages(image("${name}_albedo"), image("${name}_roughness"), image("${name}_normal"))
                },
            )
        }
    }
}

/** Reads models in the binary glTF format. They consist of a single mesh, as tools/models writes them. */
internal object GlbFile {

    private const val HEADER = 12
    private const val CHUNK_HEADER = 8

    private val locations = mapOf(
        "POSITION" to MeshData.POSITION,
        "NORMAL" to MeshData.NORMAL,
        "TANGENT" to MeshData.TANGENT,
        "TEXCOORD_0" to MeshData.TEXTURE,
    )
    private val sizes = mapOf("SCALAR" to 1, "VEC2" to 2, "VEC3" to 3, "VEC4" to 4)

    fun read(file: ByteArray): MeshData {
        val bytes = ByteBuffer.wrap(file).order(ByteOrder.LITTLE_ENDIAN)
        val jsonLength = bytes.getInt(HEADER)
        val json = Json.parseToJsonElement(String(file, HEADER + CHUNK_HEADER, jsonLength)).jsonObject

        val dataStart = HEADER + CHUNK_HEADER + jsonLength
        val dataLength = bytes.getInt(dataStart)
        val data = ByteBuffer.allocateDirect(dataLength).order(ByteOrder.nativeOrder())
        data.put(file, dataStart + CHUNK_HEADER, dataLength)

        fun JsonElement.number(key: String) = jsonObject[key]?.jsonPrimitive?.int ?: 0
        fun accessor(index: Int) = json.getValue("accessors").jsonArray[index]
        fun bufferView(accessor: JsonElement) = json.getValue("bufferViews").jsonArray[accessor.number("bufferView")]

        val primitive = json.getValue("meshes").jsonArray[0].jsonObject.getValue("primitives").jsonArray[0].jsonObject
        val attributes = primitive.getValue("attributes").jsonObject.mapNotNull { (name, index) ->
            val accessor = accessor(index.jsonPrimitive.int)
            val view = bufferView(accessor)
            MeshData.Attribute(
                location = locations[name] ?: return@mapNotNull null,
                size = sizes.getValue(accessor.jsonObject.getValue("type").jsonPrimitive.content),
                stride = view.number("byteStride"),
                offset = view.number("byteOffset") + accessor.number("byteOffset"),
            )
        }
        val indices = bufferView(accessor(primitive.getValue("indices").jsonPrimitive.int))
        data.position(indices.number("byteOffset")).limit(indices.number("byteOffset") + indices.number("byteLength"))
        val indexData = data.slice().order(ByteOrder.nativeOrder())
        data.clear()
        return MeshData(data, attributes, indexData)
    }
}
