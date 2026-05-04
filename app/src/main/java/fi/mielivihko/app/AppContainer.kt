package fi.mielivihko.app

import android.content.Context
import fi.mielivihko.app.data.repository.NoteRepositoryImpl
import fi.mielivihko.app.domain.NoteRepository
import fi.mielivihko.app.util.TagParser

class AppContainer(context: Context) {
    private val tagParser: TagParser = TagParser()
    val noteRepository: NoteRepository = NoteRepositoryImpl(
        context = context.applicationContext,
        tagParser = tagParser,
    )
}
