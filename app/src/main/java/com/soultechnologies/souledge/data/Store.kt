package com.soultechnologies.souledge.data

import java.io.File

import android.content.Context
import com.soultechnologies.souledge.core.Backdrop
import com.soultechnologies.souledge.core.BoardSize
import com.soultechnologies.souledge.core.CustomMaterial
import com.soultechnologies.souledge.core.Detail
import com.soultechnologies.souledge.core.DetailKind
import com.soultechnologies.souledge.core.LedSpec
import com.soultechnologies.souledge.core.Obstacle
import com.soultechnologies.souledge.core.Opening
import com.soultechnologies.souledge.core.ExtraLine
import com.soultechnologies.souledge.core.Packs
import com.soultechnologies.souledge.core.Prices
import com.soultechnologies.souledge.core.ProfileLengths
import com.soultechnologies.souledge.core.Project
import com.soultechnologies.souledge.core.ProjectNote
import com.soultechnologies.souledge.core.ProjectPhoto
import com.soultechnologies.souledge.core.Pt
import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.core.ShapeKind
import com.soultechnologies.souledge.core.Surface
import com.soultechnologies.souledge.core.Suspension
import com.soultechnologies.souledge.core.WorkType
import org.json.JSONArray
import org.json.JSONObject

/**
 * Small JSON store on top of SharedPreferences. Two keys: the prices the contractor
 * types once, and his saved jobs. No database, nothing to migrate.
 */
class Store(private val context: Context) {

    private val prefs = context.getSharedPreferences("souledge", Context.MODE_PRIVATE)

    fun hasPrices(): Boolean = prefs.contains(KEY_PRICES)

    fun loadPrices(): Prices {
        val raw = prefs.getString(KEY_PRICES, null) ?: return Prices()
        return try {
            val o = JSONObject(raw)
            val map = mutableMapOf<String, Double>()
            val m = o.optJSONObject("map") ?: JSONObject()
            m.keys().forEach { k -> map[k] = m.optDouble(k, 0.0) }
            Prices(map = map, marginPercent = o.optInt("margin", 25), starter = o.optBoolean("starter", false))
        } catch (e: Exception) {
            Prices()
        }
    }

    fun savePrices(prices: Prices) {
        val m = JSONObject()
        prices.map.forEach { (k, v) -> m.put(k, v) }
        val o = JSONObject().put("map", m).put("margin", prices.marginPercent).put("starter", prices.starter)
        prefs.edit().putString(KEY_PRICES, o.toString()).apply()
    }

    /**
     * His own materials. Kept in the same storage as his prices and apart from the
     * built-in list, so an app update never takes them away.
     */
    fun loadCustomMaterials(): List<CustomMaterial> {
        val raw = prefs.getString(KEY_CUSTOM_MATERIALS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val j = arr.getJSONObject(i)
                CustomMaterial(
                    key = j.optString("key"),
                    nameAr = j.optString("ar"),
                    nameEn = j.optString("en", j.optString("ar")),
                    unitAr = j.optString("unitAr", "قطعة"),
                    unitEn = j.optString("unitEn", "pc"),
                    groupAr = j.optString("groupAr", "خاماتك"),
                    groupEn = j.optString("groupEn", "Your materials")
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveCustomMaterials(list: List<CustomMaterial>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject()
                    .put("key", it.key)
                    .put("ar", it.nameAr)
                    .put("en", it.nameEn)
                    .put("unitAr", it.unitAr)
                    .put("unitEn", it.unitEn)
                    .put("groupAr", it.groupAr)
                    .put("groupEn", it.groupEn)
            )
        }
        prefs.edit().putString(KEY_CUSTOM_MATERIALS, arr.toString()).apply()
    }

    fun loadProjects(): List<Project> {
        val raw = prefs.getString(KEY_PROJECTS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i -> projectFromJson(arr.getJSONObject(i)) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveProjects(projects: List<Project>) {
        val arr = JSONArray()
        projects.forEach { arr.put(projectToJson(it)) }
        val text = arr.toString()
        // Every save keeps a copy beside it. A day's work on site must survive a
        // dropped phone, a wiped app or a bad edit, so the last good state is always
        // on disk - not only the newest one.
        backup(text)
        prefs.edit().putString(KEY_PROJECTS, text).apply()
    }

    // ---------- automatic backups ----------

    private fun backupDir(): File = File(context.filesDir, "backups").apply { mkdirs() }

    private fun backup(text: String) {
        try {
            // One copy per hour is enough to go back a day, and it cannot fill the
            // phone: the newest twelve are kept and the rest are dropped.
            val hour = System.currentTimeMillis() / (60L * 60L * 1000L)
            val file = File(backupDir(), "jobs-" + hour + ".json")
            if (!file.exists() || file.length() < text.length.toLong()) {
                file.writeText(text)
            }
            val all = backupDir().listFiles()?.sortedBy { it.name } ?: return
            if (all.size > 12) all.take(all.size - 12).forEach { it.delete() }
        } catch (e: Exception) {
            // A backup that fails must never stop him saving his work.
        }
    }

    /** The backups on disk, newest first: when they were taken, and how big they are. */
    fun backups(): List<Pair<Long, String>> = try {
        (backupDir().listFiles() ?: emptyArray())
            .filter { it.name.startsWith("jobs-") && it.name.endsWith(".json") }
            .sortedByDescending { it.name }
            .map { f ->
                val hour = f.name.removePrefix("jobs-").removeSuffix(".json").toLongOrNull() ?: 0L
                (hour * 60L * 60L * 1000L) to f.absolutePath
            }
    } catch (e: Exception) {
        emptyList()
    }

    /** Puts a backup back: every job it holds replaces what is on the phone now. */
    fun restore(path: String): List<Project>? = try {
        val raw = File(path).readText()
        val arr = JSONArray(raw)
        (0 until arr.length()).map { projectFromJson(arr.getJSONObject(it)) }
    } catch (e: Exception) {
        null
    }

    // ---------- his own shape templates ----------

    fun loadShapeTemplates(): List<Project> {
        val raw = prefs.getString(KEY_SHAPE_TEMPLATES, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { projectFromJson(arr.getJSONObject(it)) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveShapeTemplates(list: List<Project>) {
        val arr = JSONArray()
        list.forEach { arr.put(projectToJson(it)) }
        prefs.edit().putString(KEY_SHAPE_TEMPLATES, arr.toString()).apply()
    }

    fun loadSiteMode(): Boolean = prefs.getBoolean(KEY_SITE_MODE, false)

    fun saveSiteMode(on: Boolean) {
        prefs.edit().putBoolean(KEY_SITE_MODE, on).apply()
    }

    // ---------- the guide ----------

    /** Whether the walkthrough is running. Off until it is started on purpose. */
    fun loadGuideOn(): Boolean = prefs.getBoolean(KEY_GUIDE_ON, false)

    fun saveGuideOn(on: Boolean) {
        prefs.edit().putBoolean(KEY_GUIDE_ON, on).apply()
    }

    /** The phone's voice reading one short line. On by default, and he can mute it. */
    fun loadGuideSound(): Boolean = prefs.getBoolean(KEY_GUIDE_SOUND, true)

    fun saveGuideSound(on: Boolean) {
        prefs.edit().putBoolean(KEY_GUIDE_SOUND, on).apply()
    }

    /** The steps he has actually done, by name, so the guide never repeats one. */
    fun loadGuideDone(): Set<String> =
        prefs.getStringSet(KEY_GUIDE_DONE, emptySet())?.toSet() ?: emptySet()

    fun saveGuideDone(done: Set<String>) {
        prefs.edit().putStringSet(KEY_GUIDE_DONE, done).apply()
    }

    /**
     * True once the app has introduced itself with the guide. It introduces itself
     * exactly once in its life: after that the guide is a button, never a wall.
     */
    fun hasShownGuide(): Boolean = prefs.getBoolean(KEY_GUIDE_SHOWN, false)

    fun markGuideShown() {
        prefs.edit().putBoolean(KEY_GUIDE_SHOWN, true).apply()
    }

    fun loadLang(): String = prefs.getString(KEY_LANG, "ar") ?: "ar"

    fun saveLang(lang: String) {
        prefs.edit().putString(KEY_LANG, lang).apply()
    }

    // ---------- json ----------

    private fun projectToJson(p: Project): JSONObject {
        val rooms = JSONArray()
        p.rooms.forEach { rooms.put(roomToJson(it)) }
        val photos = JSONArray()
        p.photos.forEach {
            photos.put(
                JSONObject()
                    .put("id", it.id)
                    .put("path", it.path)
                    .put("caption", it.caption)
                    .put("added", it.addedMs)
            )
        }
        val notes = JSONArray()
        p.notes.forEach {
            notes.put(JSONObject().put("id", it.id).put("text", it.text).put("added", it.addedMs))
        }
        return JSONObject()
            .put("id", p.id)
            .put("name", p.name)
            .put("customer", p.customer)
            .put("phone", p.customerPhone)
            .put("address", p.customerAddress)
            .put("date", p.dateMs)
            .put("margin", p.marginPercent)
            .put("paid", p.paid)
            .put("rooms", rooms)
            .put("photos", photos)
            .put("notes", notes)
            .put("template", p.templateId ?: "")
            .put("dismissed", JSONArray().also { arr -> p.dismissedWarnings.forEach { arr.put(it) } })
            .put("scaleDen", p.scaleDenominator)
            .put("extras", JSONArray().also { arr ->
                p.extras.forEach { e ->
                    arr.put(
                        JSONObject()
                            .put("id", e.id)
                            .put("ar", e.nameAr)
                            .put("en", e.nameEn)
                            .put("unitAr", e.unitAr)
                            .put("unitEn", e.unitEn)
                            .put("qty", e.qty)
                            .put("priceKey", e.priceKey)
                    )
                }
            })
            .apply {
                val ov = JSONObject()
                p.overrides.forEach { (k, v) -> ov.put(k, v) }
                put("overrides", ov)
                p.backdrop?.let { b ->
                    put(
                        "backdrop",
                        JSONObject()
                            .put("path", b.path)
                            .put("pw", b.pixelWidth)
                            .put("ph", b.pixelHeight)
                            .put("cmPx", b.cmPerPx)
                            .put("ax", b.refAX)
                            .put("ay", b.refAY)
                            .put("bx", b.refBX)
                            .put("by", b.refBY)
                            .put("refCm", b.refCm)
                    )
                }
            }
    }

    private fun projectFromJson(o: JSONObject): Project {
        val roomsArr = o.optJSONArray("rooms") ?: JSONArray()
        val rooms = (0 until roomsArr.length()).map { roomFromJson(roomsArr.getJSONObject(it)) }
        val photosArr = o.optJSONArray("photos") ?: JSONArray()
        val photos = (0 until photosArr.length()).map {
            val j = photosArr.getJSONObject(it)
            ProjectPhoto(
                id = j.optString("id"),
                path = j.optString("path"),
                caption = j.optString("caption"),
                addedMs = j.optLong("added", System.currentTimeMillis())
            )
        }
        val notesArr = o.optJSONArray("notes") ?: JSONArray()
        val notes = (0 until notesArr.length()).map {
            val j = notesArr.getJSONObject(it)
            ProjectNote(
                id = j.optString("id"),
                text = j.optString("text"),
                addedMs = j.optLong("added", System.currentTimeMillis())
            )
        }
        val backdrop = o.optJSONObject("backdrop")?.let { j ->
            Backdrop(
                path = j.optString("path"),
                pixelWidth = j.optInt("pw", 0),
                pixelHeight = j.optInt("ph", 0),
                cmPerPx = j.optDouble("cmPx", 0.0),
                refAX = j.optDouble("ax", 0.0),
                refAY = j.optDouble("ay", 0.0),
                refBX = j.optDouble("bx", 0.0),
                refBY = j.optDouble("by", 0.0),
                refCm = j.optDouble("refCm", 0.0)
            )
        }
        return Project(
            id = o.optString("id"),
            name = o.optString("name"),
            customer = o.optString("customer"),
            customerPhone = o.optString("phone"),
            customerAddress = o.optString("address"),
            dateMs = o.optLong("date", System.currentTimeMillis()),
            rooms = rooms,
            marginPercent = o.optInt("margin", 25),
            paid = o.optDouble("paid", 0.0),
            photos = photos,
            notes = notes,
            backdrop = backdrop,
            templateId = o.optString("template", "").ifBlank { null },
            scaleDenominator = o.optInt("scaleDen", 100),
            dismissedWarnings = (0 until (o.optJSONArray("dismissed")?.length() ?: 0))
                .map { i -> o.optJSONArray("dismissed")!!.getString(i) }
                .toSet(),
            extras = (0 until (o.optJSONArray("extras")?.length() ?: 0)).map { i ->
                val j = o.optJSONArray("extras")!!.getJSONObject(i)
                ExtraLine(
                    id = j.optString("id", "x-$i"),
                    nameAr = j.optString("ar", ""),
                    nameEn = j.optString("en", j.optString("ar", "")),
                    unitAr = j.optString("unitAr", "قطعة"),
                    unitEn = j.optString("unitEn", "pc"),
                    qty = j.optInt("qty", 1),
                    priceKey = j.optString("priceKey", "")
                )
            },
            overrides = run {
                val ov = o.optJSONObject("overrides") ?: JSONObject()
                val map = mutableMapOf<String, Int>()
                ov.keys().forEach { k -> map[k] = ov.optInt(k) }
                map
            }
        )
    }

    private fun roomToJson(r: Room): JSONObject {
        val openings = JSONArray()
        r.openings.forEach {
            openings.put(
                JSONObject()
                    .put("id", it.id)
                    .put("w", it.widthCm)
                    .put("h", it.heightCm)
                    .put("count", it.count)
                    .put("door", it.door)
                    .put("off", it.offsetCm)
                    .put("side", it.side)
            )
        }
        val obstacles = JSONArray()
        r.obstacles.forEach {
            obstacles.put(
                JSONObject()
                    .put("id", it.id)
                    .put("name", it.name)
                    .put("x", it.xCm)
                    .put("y", it.yCm)
                    .put("w", it.wCm)
                    .put("h", it.hCm)
                    .put("deduct", it.deduct)
                    .put("column", it.column)
            )
        }
        val details = JSONArray()
        r.details.forEach {
            details.put(
                JSONObject()
                    .put("id", it.id)
                    .put("kind", it.kind.name)
                    .put("edge", it.edge)
                    .put("w", it.widthCm)
                    .put("drop", it.dropCm)
                    .put("levels", it.levels)
                    .put("door", it.doorCm)
            )
        }
        val outline = r.outline?.let { pts ->
            val a = JSONArray()
            pts.forEach { a.put(JSONArray().put(it.xCm).put(it.yCm)) }
            a
        }
        return JSONObject()
            .put("id", r.id)
            .put("name", r.name)
            .put("type", r.type.name)
            .put("length", r.lengthCm)
            .put("width", r.widthCm)
            .put("height", r.heightCm)
            .put("drop", r.dropCm)
            .put("board", r.boardSize.name)
            .put("thickness", r.boardThicknessMm)
            .put("omega", r.omegaSpacingCm)
            .put("cd", r.cdSpacingCm)
            .put("stud", r.studSpacingCm)
            .put("hanger", r.hangerSpacingCm)
            .put("suspension", r.suspension.name)
            .put("waste", r.wastePercent)
            .put("layers", r.layers)
            .put("openings", openings)
            .put("omegaLen", r.profileLengths.omegaM)
            .put("cdLen", r.profileLengths.cdM)
            .put("angleLen", r.profileLengths.angleM)
            .put("trackLen", r.profileLengths.trackM)
            .put("studLen", r.profileLengths.studM)
            .put("gsBox", r.packs.gypsumScrewBox)
            .put("tekBox", r.packs.tekScrewBox)
            .put("tapeRoll", r.packs.tapeRollM)
            .put("compoundBag", r.packs.compoundBagKg)
            .put("insulRoll", r.packs.insulationRollM2)
            .put("coveBand", r.coveBandCm)
            .put("batania", r.bataniaPerM)
            .put("arcLen", r.arcLengthCm)
            .put("x", r.xCm)
            .put("y", r.yCm)
            .put("note", r.noteAudio ?: "")
            .put("parent", r.parentId ?: "")
            .put("deduct", r.deductFromParent)
            .put("shape", r.shape.name)
            .put("radius", r.radiusCm)
            .put("sweep", r.sweepDeg)
            .put("steps", r.stepCount)
            .put("stepW", r.stepWidthCm)
            .put("stepD", r.stepDepthCm)
            .put("obstacles", obstacles)
            .put("details", details)
            .apply { r.colorArgb?.let { put("color", it) } }
            .put("surface", r.surface.name)
            .put("offset", r.offsetCm)
            .put("rot", r.rotDeg)
            .put("flip", r.flip)
            .put("locked", r.locked)
            .put(
                "led",
                JSONObject()
                    .put("on", r.led.enabled)
                    .put("wpm", r.led.stripWPerM)
                    .put("driverW", r.led.driverW)
                    .put("roll", r.led.rollM)
                    .put("spare", r.led.sparePercent)
            )
            .apply { if (outline != null) put("outline", outline) }
    }

    private fun roomFromJson(o: JSONObject): Room {
        val openingsArr = o.optJSONArray("openings") ?: JSONArray()
        val openings = (0 until openingsArr.length()).map {
            val j = openingsArr.getJSONObject(it)
            Opening(
                id = j.optString("id"),
                widthCm = j.optInt("w", 90),
                heightCm = j.optInt("h", 210),
                count = j.optInt("count", 1),
                door = j.optBoolean("door", true),
                offsetCm = j.optInt("off", 0),
                side = j.optInt("side", 0)
            )
        }
        val obstaclesArr = o.optJSONArray("obstacles") ?: JSONArray()
        val obstacles = (0 until obstaclesArr.length()).map {
            val j = obstaclesArr.getJSONObject(it)
            Obstacle(
                id = j.optString("id"),
                name = j.optString("name"),
                xCm = j.optInt("x", 0),
                yCm = j.optInt("y", 0),
                wCm = j.optInt("w", 40),
                hCm = j.optInt("h", 40),
                deduct = j.optBoolean("deduct", false),
                column = j.optBoolean("column", true)
            )
        }
        val detailsArr = o.optJSONArray("details") ?: JSONArray()
        val details = (0 until detailsArr.length()).map {
            val j = detailsArr.getJSONObject(it)
            Detail(
                id = j.optString("id", "det-$it"),
                kind = runCatching { DetailKind.valueOf(j.optString("kind")) }
                    .getOrDefault(DetailKind.COVE),
                edge = j.optInt("edge", 0),
                widthCm = j.optInt("w", 60),
                dropCm = j.optInt("drop", 20),
                levels = j.optInt("levels", 2),
                doorCm = j.optInt("door", 90)
            )
        }
        val ledJson = o.optJSONObject("led")
        val led = LedSpec(
            enabled = ledJson?.optBoolean("on", false) ?: false,
            stripWPerM = ledJson?.optDouble("wpm", 9.6) ?: 9.6,
            driverW = ledJson?.optDouble("driverW", 100.0) ?: 100.0,
            rollM = ledJson?.optDouble("roll", 5.0) ?: 5.0,
            sparePercent = ledJson?.optInt("spare", 10) ?: 10
        )
        val outlineArr = o.optJSONArray("outline")
        val outline = outlineArr?.let { a ->
            (0 until a.length()).map { i ->
                val pair = a.getJSONArray(i)
                Pt(pair.getDouble(0), pair.getDouble(1))
            }
        }
        return Room(
            id = o.optString("id", "room-1"),
            name = o.optString("name"),
            type = runCatching { WorkType.valueOf(o.optString("type")) }.getOrDefault(WorkType.FLAT_CEILING),
            lengthCm = o.optInt("length", 400),
            widthCm = o.optInt("width", 500),
            heightCm = o.optInt("height", 300),
            dropCm = o.optInt("drop", 15),
            boardSize = runCatching { BoardSize.valueOf(o.optString("board")) }.getOrDefault(BoardSize.B120x300),
            boardThicknessMm = o.optDouble("thickness", 12.5),
            omegaSpacingCm = o.optInt("omega", 50),
            cdSpacingCm = o.optInt("cd", 100),
            studSpacingCm = o.optInt("stud", 60),
            hangerSpacingCm = o.optInt("hanger", 80),
            suspension = runCatching { Suspension.valueOf(o.optString("suspension")) }.getOrDefault(Suspension.JANSH),
            wastePercent = o.optInt("waste", 10),
            layers = o.optInt("layers", 1),
            openings = openings,
            profileLengths = ProfileLengths(
                omegaM = o.optDouble("omegaLen", 3.0),
                cdM = o.optDouble("cdLen", 3.0),
                angleM = o.optDouble("angleLen", 3.0),
                trackM = o.optDouble("trackLen", 3.0),
                studM = o.optDouble("studLen", 3.0)
            ),
            packs = Packs(
                gypsumScrewBox = o.optDouble("gsBox", 1000.0),
                tekScrewBox = o.optDouble("tekBox", 500.0),
                tapeRollM = o.optDouble("tapeRoll", 50.0),
                compoundBagKg = o.optDouble("compoundBag", 25.0),
                insulationRollM2 = o.optDouble("insulRoll", 10.0)
            ),
            outline = outline,
            coveBandCm = o.optInt("coveBand", 30),
            bataniaPerM = o.optDouble("batania", 1.0),
            arcLengthCm = o.optInt("arcLen", 0),
            xCm = o.optInt("x", 0),
            yCm = o.optInt("y", 0),
            parentId = o.optString("parent", "").ifBlank { null },
            noteAudio = o.optString("note", "").ifBlank { null },
            deductFromParent = o.optBoolean("deduct", true),
            obstacles = obstacles,
            led = led,
            shape = runCatching { ShapeKind.valueOf(o.optString("shape", "RECT")) }
                .getOrDefault(ShapeKind.RECT),
            radiusCm = o.optInt("radius", 150),
            sweepDeg = o.optInt("sweep", 90),
            stepCount = o.optInt("steps", 3),
            stepWidthCm = o.optInt("stepW", 100),
            stepDepthCm = o.optInt("stepD", 40),
            details = details,
            colorArgb = if (o.has("color")) o.optInt("color") else null,
            surface = runCatching { Surface.valueOf(o.optString("surface", "CEILING")) }
                .getOrDefault(Surface.CEILING),
            offsetCm = o.optInt("offset", 0),
            rotDeg = o.optInt("rot", 0),
            flip = o.optBoolean("flip", false),
            locked = o.optBoolean("locked", false)
        )
    }

    companion object {
        private const val KEY_PRICES = "prices"
        private const val KEY_PROJECTS = "projects"
        private const val KEY_SHAPE_TEMPLATES = "shapeTemplates"
        private const val KEY_SITE_MODE = "siteMode"
        private const val KEY_LANG = "lang"
        private const val KEY_CUSTOM_MATERIALS = "custom_materials"
        private const val KEY_GUIDE_ON = "guide_on"
        private const val KEY_GUIDE_SOUND = "guide_sound"
        private const val KEY_GUIDE_DONE = "guide_done"
        private const val KEY_GUIDE_SHOWN = "guide_shown"
    }
}
