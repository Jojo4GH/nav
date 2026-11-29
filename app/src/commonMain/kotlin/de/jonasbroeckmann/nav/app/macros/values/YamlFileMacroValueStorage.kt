package de.jonasbroeckmann.nav.app.macros.values

import de.jonasbroeckmann.nav.Logger
import de.jonasbroeckmann.nav.config.Config
import de.jonasbroeckmann.nav.framework.utils.exists
import de.jonasbroeckmann.nav.framework.utils.sink
import de.jonasbroeckmann.nav.framework.utils.source
import de.jonasbroeckmann.nav.infoOnDebug
import kotlinx.io.files.Path
import kotlinx.io.okio.asOkioSink
import kotlinx.io.okio.asOkioSource
import okio.buffer
import okio.use

class YamlFileMacroValueStorage(
    private val file: Path,
    private val logger: Logger
) : MutableMacroValueStorage {
    private var cached: MacroValue.Dictionary? = null

    override fun value(): MacroValue.Dictionary {
        var cached = this.cached
        if (cached == null) {
            logger.infoOnDebug { "Loading values from $file" }
            cached = if (file.exists()) {
                file.source().asOkioSource().use { Config.Yaml.decodeFromSource<MacroValue.Dictionary>(it) }
            } else {
                logger.infoOnDebug { "File $file did not exist" }
                MacroValue.Dictionary()
            }
            this.cached = cached
        }
        return cached
    }

    private fun update(updater: MacroValue.Dictionary.() -> MacroValue.Dictionary) {
        val old = value()
        cached = old.updater()
        if (cached != old) {
            logger.infoOnDebug { "Updating values in $file" }
            file.sink().asOkioSink().buffer().use {
                Config.Yaml.encodeToBufferedSink(cached, it)
            }
        }
    }

    override fun contains(key: String): Boolean = key in value()

    override fun get(key: String): MacroValue? = value()[key]

    override fun set(key: String, newValue: MacroValue?) {
        update { updated(key) { newValue } }
    }

    override fun modify(key: String, modifier: (MacroValue?) -> MacroValue?) {
        update { updated(key, modifier) }
    }

    companion object {
        context(logger: Logger)
        operator fun invoke(file: Path) = YamlFileMacroValueStorage(file, logger)
    }
}
