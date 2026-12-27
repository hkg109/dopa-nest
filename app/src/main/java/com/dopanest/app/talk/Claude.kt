package com.dopanest.app.talk

import com.anthropic.client.okhttp.AnthropicOkHttpClient
import com.anthropic.core.JsonValue
import com.anthropic.errors.AnthropicException
import com.anthropic.errors.AnthropicIoException
import com.anthropic.errors.PermissionDeniedException
import com.anthropic.errors.RateLimitException
import com.anthropic.errors.UnauthorizedException
import com.anthropic.models.beta.AnthropicBeta
import com.anthropic.models.beta.messages.BetaJsonOutputFormat
import com.anthropic.models.beta.messages.BetaOutputConfig
import com.anthropic.models.beta.messages.BetaStopReason
import com.anthropic.models.beta.messages.MessageCreateParams
import com.dopanest.app.BuildConfig
import com.dopanest.app.core.AppState
import com.dopanest.app.core.Quirk
import com.dopanest.app.core.quirkChoices
import com.dopanest.app.tracking.DayDetail
import com.dopanest.app.tracking.Notice
import java.time.Duration
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject

/** 대화 한 마디. [mine]이 true면 내가 한 말이다. */
data class Talk(val text: String, val mine: Boolean)

/** 화면에 그대로 보여줄 수 있는 실패 이유 */
class TalkFailed(message: String) : Exception(message)

/** AI가 고른 못생긴 모습, 그 이유, 상황별 대사 */
class Look(val quirks: List<Quirk>, val line: String, val lines: Map<Cue, String>)

/** AI가 알림을 읽고 나눈 종류와 한마디 */
class Read(val sort: String, val line: String)

private val Sorts = listOf("식사", "배달 음식", "카페와 간식", "옷과 꾸미기", "생활용품", "게임과 구독", "교통", "취미", "기타")
private const val MaxLine = 60

/** 도파몬의 말을 Claude가 만든다. 앱에서 폰 밖으로 기록이 나가는 곳은 여기뿐이다. */
object Claude {
    private val client by lazy {
        AnthropicOkHttpClient.builder().apiKey(BuildConfig.CLAUDE_KEY).timeout(Duration.ofSeconds(40)).maxRetries(1).build()
    }

    /** [talks]의 마지막은 내가 한 말이어야 한다. */
    suspend fun reply(system: String, talks: List<Talk>): String = ask(system) {
        // 대화는 내 말로 시작해야 한다. 도파몬이 먼저 건넨 말은 system에 들어 있다.
        talks.dropWhile { !it.mine }.forEach { if (it.mine) addUserMessage(it.text) else addAssistantMessage(it.text) }
    }

    /** 하루 기록에 어울리는 못생긴 모습을 고르고, 그날 쓸 상황별 대사를 한꺼번에 쓴다. */
    suspend fun look(state: AppState, today: LocalDate, details: List<DayDetail>, notices: List<Notice>): Look {
        val choices = state.pet.quirkChoices()
        val text = mapOf("type" to "string")
        val looks = if (choices.isEmpty()) emptyMap() else mapOf("looks" to mapOf("type" to "array", "items" to text + ("enum" to choices.map { it.name })))
        val answer = pick(state.lookBrief(today, details, notices), "이 하루에 어울리게 써줘.", looks + ("line" to text) + Cue.entries.associate { it.name to text })
        fun line(name: String) = answer.optString(name).replace("\n", " ").trim().take(MaxLine)
        val names = answer.optJSONArray("looks")?.run { List(length()) { optString(it) } }.orEmpty()
        return Look(names.mapNotNull { name -> choices.find { it.name == name } }, line("line"), Cue.entries.associateWith { line(it.name) }.filterValues { it.isNotEmpty() })
    }

    /** 방금 온 알림의 종류를 나누고 한마디 한다. */
    suspend fun read(state: AppState, notice: Notice, before: List<Notice>): Read {
        val answer = pick(
            state.noticeBrief(LocalDate.now(), notice, before), "방금 온 알림을 분석해줘.",
            mapOf("sort" to mapOf("type" to "string", "enum" to Sorts), "line" to mapOf("type" to "string")),
        )
        return Read(answer.optString("sort"), answer.optString("line").take(MaxLine))
    }

    /** 답을 정해진 모양의 JSON으로 받는다. */
    private suspend fun pick(system: String, request: String, fields: Map<String, Any>): JSONObject {
        val schema = BetaJsonOutputFormat.Schema.builder()
            .putAdditionalProperty("type", JsonValue.from("object"))
            .putAdditionalProperty("properties", JsonValue.from(fields))
            .putAdditionalProperty("required", JsonValue.from(fields.keys.toList()))
            .putAdditionalProperty("additionalProperties", JsonValue.from(false))
            .build()
        val text = ask(system, BetaJsonOutputFormat.builder().schema(schema).build()) { addUserMessage(request) }
        return try {
            JSONObject(text)
        } catch (e: JSONException) {
            throw TalkFailed("답을 받지 못했습니다. 다시 보내세요")
        }
    }

    private suspend fun ask(system: String, format: BetaJsonOutputFormat? = null, talk: MessageCreateParams.Builder.() -> Unit): String = withContext(Dispatchers.IO) {
        if (BuildConfig.CLAUDE_KEY.isEmpty()) throw TalkFailed("Claude API 키가 없습니다")
        val request = MessageCreateParams.builder()
            .model("claude-opus-5-6")
            .maxTokens(4000)
            .system(system)
            .outputConfig(BetaOutputConfig.builder().effort(BetaOutputConfig.Effort.LOW).apply { if (format != null) format(format) }.build())
            .fallbacksDefault()
            .addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01)
            .apply(talk)
            .build()
        val answer = try {
            client.beta().messages().create(request)
        } catch (e: UnauthorizedException) {
            throw TalkFailed("Claude API 키를 확인하세요")
        } catch (e: PermissionDeniedException) {
            throw TalkFailed("이 API 키로는 대화할 수 없습니다")
        } catch (e: RateLimitException) {
            throw TalkFailed("요청이 많습니다. 잠시 뒤 다시 보내세요")
        } catch (e: AnthropicIoException) {
            throw TalkFailed("인터넷 연결을 확인하세요")
        } catch (e: AnthropicException) {
            throw TalkFailed("답을 받지 못했습니다. 다시 보내세요")
        }
        // 말을 끝맺지 못했거나(max_tokens) 모양이 어긋난 답(schema_enforcement_failed)은 쓰지 않는다.
        when (answer.stopReason().orElse(null)) {
            BetaStopReason.END_TURN -> Unit
            BetaStopReason.REFUSAL -> throw TalkFailed("이 이야기에는 답할 수 없습니다")
            else -> throw TalkFailed("답을 받지 못했습니다. 다시 보내세요")
        }
        answer.content().mapNotNull { it.text().orElse(null)?.text() }.joinToString("").trim()
            .ifEmpty { throw TalkFailed("답을 받지 못했습니다. 다시 보내세요") }
    }
}
