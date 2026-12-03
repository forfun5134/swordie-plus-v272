package net.swordie.webapi.http

import org.apache.logging.log4j.LogManager
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.HttpURLConnection
import java.net.URL

/** A plain form POST that reads back a JSON object. */
object HttpUtil {

    private val log = LogManager.getLogger()

    @JvmStatic
    fun doPost(url: String, data: String): JSONObject? {
        var out: PrintWriter? = null
        var `in`: BufferedReader? = null
        val result = StringBuilder()
        try {
            val realUrl = URL(url)
            val conn = realUrl.openConnection() as HttpURLConnection

            conn.requestMethod = "POST"
            conn.setRequestProperty("accept", "*/*")
            conn.setRequestProperty("connection", "Keep-Alive")
            conn.setRequestProperty("user-agent", "Mozilla/4.0 (compatible; MSIE 6.0; Windows NT 5.1; SV1)")

            conn.doOutput = true
            conn.doInput = true

            out = PrintWriter(conn.outputStream)
            out.print(data)
            out.flush()

            `in` = BufferedReader(InputStreamReader(conn.inputStream))
            var line: String? = `in`.readLine()
            while (line != null) {
                result.append(line)
                line = `in`.readLine()
            }

            return JSONObject(result.toString())
        } catch (e: Exception) {
            log.error("HttpUtil.doPost", e)
        } finally {
            try {
                out?.close()
                `in`?.close()
            } catch (ex: IOException) {
                log.error("HttpUtil.doPost", ex)
            }
        }
        return null
    }
}
