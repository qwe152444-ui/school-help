package com.schoolhelp.app.feature.electricity.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * 安徽工程大学宿舍电费查询——严格按 电费查询接口说明.md 的请求格式实现，
 * 字段、URL、固定值全部照抄文档，不新增不编造。该接口匿名可调用，不需要登录态。
 */
class ElectricityApi(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build(),
) {
    companion object {
        private const val URL = "http://tysf.ahpu.edu.cn:8063/web/Common/Tsm.html"
        private const val AID = "0030000000002501"
        private const val ACCOUNT = "52885"
        private const val AREA_NAME = "安徽工程大学"
    }

    data class RoomInfo(
        val retCode: String,
        val errMsg: String,
        val buildingId: String,
        val buildingName: String,
        val roomId: String,
    )

    sealed interface ApiResult {
        data class Success(val info: RoomInfo) : ApiResult
        data class Failure(val message: String) : ApiResult
    }

    suspend fun queryRoomInfo(buildingId: String, buildingName: String, roomId: String): ApiResult =
        withContext(Dispatchers.IO) {
            try {
                val payload = JSONObject().put(
                    "query_elec_roominfo",
                    JSONObject()
                        .put("aid", AID)
                        .put("account", ACCOUNT)
                        .put("room", JSONObject().put("roomid", roomId).put("room", roomId))
                        .put("floor", JSONObject().put("floorid", "").put("floor", ""))
                        .put("area", JSONObject().put("area", AREA_NAME).put("areaname", AREA_NAME))
                        .put(
                            "building",
                            JSONObject().put("buildingid", buildingId).put("building", buildingName),
                        ),
                )

                val formBody = FormBody.Builder()
                    .add("jsondata", payload.toString())
                    .add("funname", "synjones.onecard.query.elec.roominfo")
                    .add("json", "true")
                    .build()

                val request = Request.Builder()
                    .url(URL)
                    .post(formBody)
                    .header("X-Requested-With", "XMLHttpRequest")
                    .header("Referer", "http://tysf.ahpu.edu.cn:8063/web/common/checkEle.html")
                    .header("Accept", "application/json, text/javascript, */*; q=0.01")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext ApiResult.Failure("HTTP ${response.code}")
                    }
                    val bodyStr = response.body?.string().orEmpty()
                    val root = JSONObject(bodyStr).getJSONObject("query_elec_roominfo")
                    val building = root.optJSONObject("building")
                    val room = root.optJSONObject("room")
                    ApiResult.Success(
                        RoomInfo(
                            retCode = root.optString("retcode", ""),
                            errMsg = root.optString("errmsg", ""),
                            buildingId = building?.optString("buildingid", buildingId) ?: buildingId,
                            buildingName = building?.optString("building", buildingName) ?: buildingName,
                            roomId = room?.optString("roomid", roomId) ?: roomId,
                        ),
                    )
                }
            } catch (io: IOException) {
                ApiResult.Failure(io.message ?: "网络请求失败")
            } catch (e: Exception) {
                ApiResult.Failure(e.message ?: "解析响应失败")
            }
        }
}
