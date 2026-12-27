# 개발환경과 기술 스택

## 1. 설치할 것

| 프로그램 | 버전 | 메모 |
| --- | --- | --- |
| Android Studio | 최신 안정 버전 | Java가 함께 들어 있어서 따로 설치하지 않는다 |
| Android SDK | API 35 | Android Studio의 SDK Manager에서 설치한다 |
| Git | 최신 버전 | |
| 안드로이드 폰 | Android 8.0 이상 | 자동 측정은 평소 쓰던 폰으로 테스트한다 |

Gradle은 따로 설치하지 않는다. 프로젝트의 `gradlew`가 맞는 버전을 받는다.

## 2. 처음 실행하기

1. 프로젝트를 받고 `dev`로 이동한다.

   ```
   git clone https://github.com/hkg109/dopa-nest.git
   cd dopa-nest
   git switch dev
   ```

2. Android Studio에서 **Open**을 누르고 `dopa-nest` 폴더를 고른다. `app` 폴더를 고르면 안 된다.
3. 아래쪽의 Sync가 끝날 때까지 기다린다. 처음에는 라이브러리를 받느라 오래 걸린다.
4. 폰에서 **설정 → 휴대전화 정보 → 소프트웨어 정보 → 빌드번호**를 7번 누른다. 폰마다 메뉴 이름이 조금 다르다.
5. **개발자 옵션 → USB 디버깅**을 켜고 USB로 연결한 뒤, 폰에 뜨는 허용을 누른다.
6. Android Studio 위쪽에서 내 폰을 고르고 초록색 실행 버튼을 누른다.

도깨비불 선택 버튼 3개가 보이면 성공이다.

## 3. 작업 시작하기

```
git switch dev
git pull origin dev
git switch -c feature/DP-3-intro
```

번호와 이름은 자기 것으로 바꾼다. 담당표는 `CLAUDE.md`, 화면 함수는 `docs/SPEC.md` 12장에 있다.
AI는 저장소 맨 위 폴더에서 실행한다. 그래야 `CLAUDE.md`를 읽는다.

## 4. 기술 스택

| 하는 일 | 기술 | 지금 상태 |
| --- | --- | --- |
| 언어 | Kotlin 2.2.20 | 들어 있음 |
| 화면 | Jetpack Compose (BOM 2025.06.01), Material 3 | 들어 있음 |
| 상태 관리 | ViewModel + StateFlow (Lifecycle 2.9.1) | 들어 있음 |
| 화면 이동 | `core/AppViewModel.kt`의 `Screen` 값 | 들어 있음 |
| 저장 | DataStore 1.1.7 (`core/AppStorage.kt`) | 들어 있음 |
| 사용 시간, 수면 | UsageStatsManager (안드로이드 기본 기능) | 권한만 등록됨. DP-10에서 구현 |
| 결제 알림 | NotificationListenerService (안드로이드 기본 기능) | DP-12를 할 때 1번이 등록 |
| 요괴 | 투명 PNG를 Compose로 겹치기 | 지금은 임시 도형 |
| 때리기 | Compose 애니메이션, SoundPool | DP-14에서 구현 |
| 친구 연결 | Firebase | 오늘은 만들지 않음 |

빌드 버전: Android Gradle Plugin 8.13.0, Gradle 8.14.3, compileSdk·targetSdk 35, minSdk 26, 패키지명 `com.dopanest.app`

버전은 `gradle/libs.versions.toml`에 모여 있고 1번만 바꾼다. Android Studio가 업그레이드를 권해도 누르지 않는다.

## 5. 막혔을 때

| 증상 | 해결 |
| --- | --- |
| SDK location not found | 터미널 대신 Android Studio로 한 번 연다. `local.properties`가 자동으로 생긴다 |
| SDK 35가 없다고 나옴 | Tools → SDK Manager에서 Android API 35를 설치한다 |
| 폰이 목록에 없음 | 케이블을 바꿔 보고, 폰에서 USB 디버깅 허용을 다시 누른다 |
| Sync 실패 | 인터넷을 확인하고 File → Sync Project with Gradle Files를 누른다 |
| 그래도 안 됨 | 오류 문구 전체를 복사해 자기 AI에게 붙여 넣는다 |

`local.properties`, API 키, `google-services.json`은 커밋하지 않는다.
