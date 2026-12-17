package com.sebastianstrus.chesshub.data.storage

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/**
 * A value that lives in memory and is saved to disk behind the scenes.
 *
 * Changes are visible immediately, which keeps switches and the board snappy; writing happens in
 * the background and a burst of changes is written once.
 */
class PersistedState<T>(
    private val store: DataStore<T>,
    private val scope: CoroutineScope,
    default: T,
) {
    private val current = MutableStateFlow(default)
    val state: StateFlow<T> = current.asStateFlow()
    val value: T get() = current.value

    private val pendingWrites = Channel<Unit>(Channel.CONFLATED)

    private val loading = scope.launch(Dispatchers.IO) {
        try {
            current.value = store.data.first()
        } catch (_: IOException) {
            // Unreadable storage: carry on with the defaults instead of refusing to start.
        }
    }

    init {
        scope.launch(Dispatchers.IO) {
            for (write in pendingWrites) {
                try {
                    store.updateData { current.value }
                } catch (_: IOException) {
                    // A full disk must not crash the app; the next change tries again.
                }
            }
        }
    }

    suspend fun awaitLoaded() = loading.join()

    /** Applies [transform] right away, or as soon as the saved value has been read. */
    fun update(transform: (T) -> T) {
        if (loading.isCompleted) {
            apply(transform)
        } else {
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                awaitLoaded()
                apply(transform)
            }
        }
    }

    private fun apply(transform: (T) -> T) {
        current.update(transform)
        pendingWrites.trySend(Unit)
    }
}

/** Creates a [PersistedState] that is stored as JSON in `files/datastore/<fileName>`. */
fun <T> Context.persistedState(
    fileName: String,
    serializer: KSerializer<T>,
    default: T,
    scope: CoroutineScope,
): PersistedState<T> = PersistedState(
    store = DataStoreFactory.create(
        serializer = JsonSerializer(serializer, default),
        corruptionHandler = ReplaceFileCorruptionHandler { default },
        produceFile = { dataStoreFile(fileName) },
    ),
    scope = scope,
    default = default,
)

class JsonSerializer<T>(
    private val serializer: KSerializer<T>,
    override val defaultValue: T,
) : Serializer<T> {

    override suspend fun readFrom(input: InputStream): T = try {
        json.decodeFromString(serializer, input.readBytes().decodeToString())
    } catch (error: SerializationException) {
        throw CorruptionException("Cannot read the stored value", error)
    }

    override suspend fun writeTo(t: T, output: OutputStream) =
        output.write(json.encodeToString(serializer, t).encodeToByteArray())

    private companion object {
        // Fields that are unknown or missing after an update must not wipe the user's data.
        val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }
    }
}
