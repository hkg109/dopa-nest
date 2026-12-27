package com.dopanest.app.tracking

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.provider.Telephony
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import com.dopanest.app.R
import com.dopanest.app.tracking.NoticeKind.Food
import com.dopanest.app.tracking.NoticeKind.Parcel
import com.dopanest.app.tracking.NoticeKind.Pay

private val All = setOf(Pay, Food, Parcel)

/** 읽어도 되는 앱. 카카오톡은 다른 사람과 나눈 말이 섞여 있어서 넣지 않는다. */
private val Allowed = mapOf(
    Pay to listOf(
        "viva.republica.toss", "com.kakaobank.channel", "com.kakaopay.app", "com.naverfin.payapp", "com.samsung.android.spay",
        "com.shcard.smartpay", "com.kbcard.cxh.appcard", "com.hyundaicard.appcard", "com.lcacApp", "com.wooricard.smartapp",
        "com.hanaskcard.paycla", "nh.smart.nhallonepay",
    ),
    Food to listOf("com.sampleapp", "com.fineapp.yogiyo", "com.coupang.mobile.eats"),
    Parcel to listOf(
        "com.coupang.mobile", "com.musinsa.store", "com.elevenst", "com.ebay.kr.gmarket", "com.croquis.zigzag", "com.banhala.android",
        "com.alibaba.aliexpresshd", "com.einnovation.temu", "com.oliveyoung", "com.dbs.kurly.m2",
    ),
).flatMap { (kind, apps) -> apps.map { it to setOf(kind) } }.toMap()

/** DP-12 정해 둔 앱과 문자, 우리 앱의 알림만 읽는다. 나머지는 글을 꺼내 보지도 않고 버린다. */
class NoticeListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val kinds = Allowed[sbn.packageName]
            ?: All.takeIf { sbn.packageName == packageName || sbn.packageName == Telephony.Sms.getDefaultSmsPackage(this) } ?: return
        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val body = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
        parseNotice(kinds, "$title $body", sbn.postTime)?.let(Notices.of(this)::add)
    }

    companion object {
        fun allowed(context: Context) = context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)
        fun openSettings(context: Context) = context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }
}

private val examples = listOf(
    "신한카드 승인" to "홍*동 23,000원 일시불 22:41 달밤치킨", "구름옷장" to "주문하신 겨울 후드티 배송이 시작되었습니다",
    "국민카드 승인" to "홍*동 89,000원 일시불 01:12 구름옷장", "달밤치킨" to "라이더가 음식을 가지고 출발했습니다",
    "현대카드 승인" to "홍*동 4,500원 일시불 08:20 숲속커피",
)

/** 시연용으로 보낸 알림. 화면에 보여주기만 하고 저장하지 않는다. */
class Example(val title: String, val text: String, val time: Long, val real: Boolean)

/** 시연용. 진짜 알림을 띄우고 [NoticeListener]가 스스로 읽게 한다. 알림을 읽을 권한이 없으면 앱 안에서 바로 읽는다. */
@SuppressLint("MissingPermission")
fun sendExample(context: Context): Example {
    val turn = context.getSharedPreferences("notices", Context.MODE_PRIVATE).run { getInt("example", 0).also { edit().putInt("example", it + 1).apply() } }
    val (title, text) = examples[turn % examples.size]
    val manager = NotificationManagerCompat.from(context)
    val example = Example(title, text, System.currentTimeMillis(), NoticeListener.allowed(context) && manager.areNotificationsEnabled())
    // 지난번에 보낸 같은 예시와 하나로 합쳐지지 않게 지우고 보낸다.
    val notice = parseNotice(All, "$title $text", example.time)
    if (notice != null) Notices.of(context).remove(notice)
    if (!example.real) {
        notice?.let(Notices.of(context)::add)
        return example
    }
    manager.createNotificationChannel(NotificationChannel("example_high", "예시 알림", NotificationManager.IMPORTANCE_HIGH))
    manager.notify(turn, Notification.Builder(context, "example_high").setSmallIcon(R.mipmap.ic_launcher).setContentTitle(title).setContentText(text).setAutoCancel(true).build())
    return example
}
