package dev.dimension.flare.ui.presenter

import androidx.compose.runtime.Composable
import dev.dimension.flare.common.decodeJson
import dev.dimension.flare.data.model.DataExport
import dev.dimension.flare.ui.presenter.settings.ImportAppDatabasePresenter
import kotlinx.serialization.json.JsonElement

public class ImportDataPresenter(
    private val jsonContent: String,
    private val extraImport: (suspend (JsonElement?) -> Unit)? = null,
) : PresenterBase<ImportState>() {
    @Composable
    override fun body(): ImportState =
        object : ImportState {
            override suspend fun import() {
                this@ImportDataPresenter.import()
            }
        }

    internal suspend fun import() {
        val export = jsonContent.decodeJson(DataExport.serializer())

        val importAppDatabasePresenter = ImportAppDatabasePresenter(export.appDatabase.toString())
        importAppDatabasePresenter.import()

        val importSettingsPresenter = ImportSettingsPresenter(export.settings.toString())
        importSettingsPresenter.import()

        extraImport?.invoke(export.extras)
    }
}
