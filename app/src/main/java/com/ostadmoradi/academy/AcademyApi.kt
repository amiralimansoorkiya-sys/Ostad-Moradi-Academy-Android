package com.ostadmoradi.academy

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object AcademyApi {
    private fun request(base: String, path: String, method: String = "GET", token: String? = null, body: JSONObject? = null): JSONObject {
        val url = URL(base.trimEnd('/') + path)
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 12000
            readTimeout = 12000
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            if (token != null) setRequestProperty("Authorization", "Bearer $token")
        }
        try {
            if (body != null) connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: "{}"
            val result = JSONObject(text)
            if (connection.responseCode !in 200..299) throw IllegalStateException(result.optString("error", "خطای ارتباط با سرور"))
            return result
        } finally { connection.disconnect() }
    }

    fun health(base: String) = request(base, "/api/health")
    fun login(base: String, username: String, password: String): String {
        val body = JSONObject().put("username", username).put("password", password)
        return request(base, "/api/admin/login", "POST", body = body).getString("token")
    }
    fun loadPublished(base: String): JSONObject = request(base, "/api/content")
    fun saveContent(base: String, token: String, terms: List<String>, lessons: List<String>, words: List<String>, questions: List<String>, materials: List<String>) {
        fun items(values: List<String>) = JSONArray().also { array ->
            values.forEach { value -> array.put(JSONObject().put("title", value).put("published", true)) }
        }
        val body = JSONObject()
            .put("terms", items(terms)).put("lessons", items(lessons))
            .put("words", items(words)).put("questions", items(questions))
            .put("materials", items(materials))
        request(base, "/api/admin/content", "PUT", token, body)
    }
    fun values(content: JSONObject, key: String): List<String> {
        val array = content.optJSONArray(key) ?: return emptyList()
        return (0 until array.length()).mapNotNull { i ->
            val item = array.optJSONObject(i)
            item?.optString("title")?.takeIf { it.isNotBlank() }
        }
    }
}
