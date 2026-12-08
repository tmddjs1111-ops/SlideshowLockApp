# 슬라이드 액자 잠금 (SlideshowKioskApp)

안드로이드 기기를 사진 액자 키오스크로 쓰는 앱입니다. 사진 슬라이드쇼를 띄우고 화면을 잠가 다른 조작을 막습니다.

- Kotlin + Jetpack Compose, minSdk 24 / targetSdk 36
- Gradle 9.6 (wrapper 포함), JDK 17

## 다른 컴퓨터에서 작업 시작하기

1. 저장소 받기
   ```
   git clone https://github.com/tmddjs1111-ops/SlideshowLockApp.git
   ```
2. Android Studio로 폴더를 엽니다. 처음 열면 Gradle 동기화가 돌고, `local.properties`(SDK 경로)는 자동으로 만들어집니다. 이 파일은 컴퓨터마다 달라서 git에 올리지 않습니다.
3. JDK 17이 필요합니다. Android Studio에 들어 있는 JDK를 쓰면 됩니다.
4. 기기를 연결하고 Run 하거나, 명령줄에서 빌드합니다.
   ```
   gradlew assembleDebug
   ```
   APK는 `app/build/outputs/apk/debug/`에 생깁니다.

작업을 마치면 `git push`, 다른 컴퓨터에서 이어서 할 때는 먼저 `git pull` 하세요.

## 사용법

- 메인 화면에서 사진을 고르고 "슬라이드쇼 시작 (잠금)"을 누릅니다.
- 잠금 해제: 화면 **오른쪽 가운데를 빠르게 3번 탭**하면 비밀번호 창이 뜹니다. 기본 비밀번호는 `0000`이고 설정에서 바꿀 수 있습니다.
- 아무 조작 없이 설정한 시간(기본 30초)이 지나면 자동으로 슬라이드쇼와 잠금이 시작됩니다.
- 사진마다 "위치 조절"로 확대와 위치를 맞춰 저장할 수 있습니다.

## 완전 잠금 모드 (Device Owner)

기본 상태에서는 상태바·내비바 위에 투명한 막을 씌우는 방식으로 잠급니다. 완전한 키오스크 잠금을 쓰려면 앱을 Device Owner로 등록합니다.

1. 기기에서 USB 디버깅을 켜고 PC에 연결합니다.
2. 기기의 Google·삼성 등 **모든 계정을 잠시 삭제**합니다. 계정이 있으면 등록이 실패합니다.
3. 앱을 설치한 뒤 [`scripts/run_kiosk_setup.bat`](scripts/run_kiosk_setup.bat)을 실행합니다. 직접 하려면:
   ```
   adb shell dpm set-device-owner com.example.slideshowkioskapp/.KioskDeviceAdminReceiver
   ```
4. 등록이 끝나면 계정에 다시 로그인해도 됩니다.

등록 후에는 설정의 "허용된 앱"에 넣은 앱만 잠금 중에 열 수 있습니다.

## 코드 구조

| 파일 | 역할 |
|---|---|
| `MainActivity.kt` | 메인 화면, 화면 전환, 잠금 처리(Lock Task / 오버레이) |
| `SlideshowScreen.kt` | 슬라이드쇼, 잠금 해제 탭, 비밀번호 창 |
| `SettingsScreen.kt` | 비밀번호, 전환 시간, 애니메이션, 화면보호기 시간, 허용 앱 |
| `ImageAdjustScreen.kt` | 사진별 확대·위치 조절 |
| `SettingsStore.kt` | DataStore 저장소 |
| `KioskDeviceAdminReceiver.kt` | Device Owner 등록용 리시버 |

`Navigation.kt`, `NavigationKeys.kt`, `ui/main/`, `data/`는 프로젝트 템플릿에서 남은 파일로, 지금은 쓰지 않습니다.
