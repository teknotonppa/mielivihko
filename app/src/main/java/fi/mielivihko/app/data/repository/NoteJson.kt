package fi.mielivihko.app.data.repository

import fi.mielivihko.app.domain.ChecklistItem
import fi.mielivihko.app.domain.Note
import fi.mielivihko.app.domain.NoteColor
import fi.mielivihko.app.domain.NoteType
import org.json.JSONArray
import org.json.JSONObject

object NoteJson {
    fun serialize(notes: List<Note>): String {
        val arr = JSONArray()
        notes.forEach { n ->
            val o = JSONObject()
            o.put("id", n.id)
            o.put("body", n.body)
            o.put("derivedTitle", n.derivedTitle ?: JSONObject.NULL)
            o.put("createdAt", n.createdAt)
            o.put("updatedAt", n.updatedAt)
            o.put("archivedAt", n.archivedAt ?: JSONObject.NULL)
            o.put("deletedAt", n.deletedAt ?: JSONObject.NULL)
            o.put("pinned", n.pinned)
            o.put("pinnedOrder", n.pinnedOrder ?: JSONObject.NULL)
            o.put("color", n.color.name)
            o.put("tags", JSONArray(n.tags))
            o.put("type", n.type.name)
            val itemsArr = JSONArray()
            n.checklistItems.forEach { item ->
                val io = JSONObject()
                io.put("id", item.id)
                io.put("text", item.text)
                io.put("checked", item.checked)
                io.put("order", item.order)
                io.put("parentId", item.parentId ?: JSONObject.NULL)
                itemsArr.put(io)
            }
            o.put("checklistItems", itemsArr)
            o.put("done", n.done)
            o.put("doneAt", n.doneAt ?: JSONObject.NULL)
            arr.put(o)
        }
        return arr.toString()
    }

    fun parse(raw: String): List<Note> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val tagsArr = o.getJSONArray("tags")
                val itemsArr = o.optJSONArray("checklistItems") ?: JSONArray()
                Note(
                    id = o.getString("id"),
                    body = o.getString("body"),
                    derivedTitle = o.optString("derivedTitle").takeIf { it.isNotEmpty() && !o.isNull("derivedTitle") },
                    createdAt = o.getLong("createdAt"),
                    updatedAt = o.getLong("updatedAt"),
                    archivedAt = if (o.isNull("archivedAt")) null else o.getLong("archivedAt"),
                    deletedAt = if (o.isNull("deletedAt")) null else o.getLong("deletedAt"),
                    pinned = o.getBoolean("pinned"),
                    pinnedOrder = if (o.isNull("pinnedOrder")) null else o.getInt("pinnedOrder"),
                    color = runCatching { NoteColor.valueOf(o.getString("color")) }.getOrDefault(NoteColor.NONE),
                    tags = (0 until tagsArr.length()).map { tagsArr.getString(it) },
                    type = runCatching { NoteType.valueOf(o.getString("type")) }.getOrDefault(NoteType.TEXT),
                    checklistItems = (0 until itemsArr.length()).map { idx ->
                        val io = itemsArr.getJSONObject(idx)
                        ChecklistItem(
                            id = io.getString("id"),
                            text = io.getString("text"),
                            checked = io.getBoolean("checked"),
                            order = io.optInt("order", idx),
                            parentId = if (io.isNull("parentId")) null else io.optString("parentId").takeIf { it.isNotEmpty() },
                        )
                    }.sortedBy { it.order },
                    done = o.optBoolean("done", false),
                    doneAt = if (o.isNull("doneAt")) null else o.optLong("doneAt").takeIf { it != 0L },
                )
            }
        }.getOrDefault(emptyList())
    }
}
