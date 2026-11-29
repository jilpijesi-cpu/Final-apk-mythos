package com.build.mythos

import org.json.JSONArray
import org.json.JSONObject

// Deklarasi alat bawaan (skema function-call). Dipecah dari MainActivity.kt: isi tidak berubah.
// Hanya deklarasi alat aplikasi yang dijembatani ke mesin cc (CcBridge.kt: konektor, dana tertahan, berangkas).
// Alat file/shell/build/web/gambar milik agen API ada di paket cc; deklarasi jalur lama (run_command, write_file, build_apk, dst.) sudah dihapus.

/** Satu deklarasi alat: semua parameter bertipe string dan wajib. */
internal fun decl(name: String, desc: String, vararg params: Pair<String, String>): JSONObject =
    declOpt(name, desc, emptySet(), *params)

/** Seperti [decl], tetapi parameter yang namanya ada di [optional] tidak masuk daftar "required". */
internal fun declOpt(name: String, desc: String, optional: Set<String>, vararg params: Pair<String, String>): JSONObject {
    val props = JSONObject()
    val req = JSONArray()
    for ((n, d) in params) {
        props.put(n, JSONObject().put("type", "string").put("description", d))
        if (n !in optional) req.put(n)
    }
    return JSONObject().put("name", name).put("description", desc)
        .put("parameters", JSONObject().put("type", "object").put("properties", props).put("required", req))
}

/** Daftar deklarasi alat aplikasi untuk jembatan cc. [desk] = petunjuk isi parameter "deskripsi" yang dipakai bersama oleh tiap alat. */
internal fun buildBaseTools(desk: String): JSONArray =
    JSONArray().put(
        JSONObject().put(
            "functionDeclarations",
            JSONArray()
                .put(
                    decl(
                        "berangkas_baca",
                        "Purpose: read the app vault (official rules, scripts, guides, and templates bundled inside the APK). Usage: provide a relative path (e.g. INDEKS.md or skrip/kita-cek.sh); empty or . = directory listing. Notes: read-only (cannot be modified, updated automatically when the APK is upgraded); start with INDEKS.md and ATURAN.md at the start of a task, and open only what you need.",
                        "deskripsi" to desk, "jalur" to "Relative path inside the vault, e.g. INDEKS.md or skrip/kita-cek.sh; leave empty for directory listing"
                    )
                )
                .put(
                    decl(
                        "berangkas_salin",
                        "Purpose: copy a file or folder from the app vault to ~/.mythos/berangkas so it can be executed or copied elsewhere. Usage: provide sumber as a relative path inside the vault (leave empty to copy everything). Notes: the copy is recreated on every call; unavailable in read-only mode; answer readiness questions ('is the app ready?') by copying skrip/kita-cek.sh, running it, and reporting its output verbatim—never judge readiness from an empty workspace folder.",
                        "deskripsi" to desk, "sumber" to "Relative path inside the vault (file or folder), e.g. skrip/kita-cek.sh; leave empty to copy everything"
                    )
                )
                .also { arr -> for (d in danaToolDecls(desk)) arr.put(d) } // pendamping dana tertahan (DanaTertahanIntegration.kt)
        )
    )
