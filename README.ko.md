# einkboard

<img src="docs/images/icon.svg" alt="einkboard 유선 키보드 아이콘" width="88">

[English](README.md) · [v1.0.0 APK 다운로드](https://github.com/aulait91/einkboard/releases/download/v1.0.0/einkboard-v1.0.0.apk) · [릴리스 노트](https://github.com/aulait91/einkboard/releases/tag/v1.0.0)

einkboard는 이잉크 리더에서 영어와 한글을 입력하기 위한 오프라인 Android 키보드입니다. 흑백 키의 경계와 터치 영역이 일치합니다. 키를 누르면 글자 위치를 유지하면서 키 안쪽 상단에 검은 바를 표시합니다.

![BOOX Page의 단모음 키보드](docs/images/danmoeum.png)

## 설치

1. 위 링크에서 서명된 APK를 받습니다. Android 9 이상에서 설치를 진행하고, 안내가 뜨면 APK를 여는 앱에 설치를 허용합니다.
2. 앱 목록에서 **einkboard → 입력기 활성화 관리**를 열고 Android의 입력기 보안 경고를 확인한 뒤 einkboard를 켭니다.
3. **입력기 선택 → einkboard**를 고릅니다. 기존 키보드도 활성 상태로 두면 같은 선택창에서 언제든 돌아갈 수 있습니다.

## 주요 조작

| 키 | 사용법 |
|---|---|
| 한/영 | 짧게 누르면 영어 QWERTY와 마지막 한국어 배열을 전환합니다. 길게 눌러 표준 두벌식과 단모음 중 하나를 탭하거나 해당 줄로 끌어 손을 뗍니다. |
| 영문 Shift | 한 번은 다음 한 글자만 대문자, 두 번째는 대문자 고정, 세 번째는 소문자입니다. 두 번째 탭의 시간 제한은 없습니다. |
| 삭제 | 조합 중에는 한 단계씩, 확정 후에는 글자를 지웁니다. 450ms 동안 누르면 80ms 간격으로 연속 삭제합니다. |
| 특수문자 | 두 페이지에서 54개 기호를 입력합니다. 문자 복귀 키를 누르면 직전 배열로 돌아갑니다. |
| 단모음 연타 | 같은 자음이나 모음을 연타해 쌍자음·변형 모음을 만듭니다. 설정에서 기본 300ms를 150~600ms 범위에서 50ms씩 조절할 수 있습니다. |

다섯 배열에 숫자열이 있고 하단 기능 키와 삭제 키의 위치가 같습니다. 정수·소수·부호·전화번호·PIN 창에는 전용 키패드가 나타납니다. Enter는 입력창의 검색·이동·완료·줄바꿈을 따릅니다. 문장 중간 수정과 선택 영역 대체도 지원합니다.

[영어](docs/images/english.png) · [두벌식](docs/images/dubeol.png) · [기호 1](docs/images/symbols-1.png) · [기호 2](docs/images/symbols-2.png) · [배열 선택](docs/images/chooser.png) · [검은 바](docs/images/black-bar.png) · [설정](docs/images/settings.png)

## 지원 범위와 개인정보

설치 기준은 Android 9(API 28) 이상입니다. 승인된 키보드는 BOOX Poke2(Android 9)와 BOOX Page(Android 11)에서 실기 검증과 사용자 평가를 마쳤습니다. 이잉크 잔상·피드백 체감과 적절한 연타 시간은 기기와 입력 습관에 따라 다릅니다. 터치 영역은 고정이며 추천어·자동완성은 제공하지 않습니다. Poke2에서 일부 EinkBro 웹 본문 입력창은 einkboard와 KeliBoard 모두 입력되지 않았으며 원인은 미확정입니다. 교보 eBook과 교보전자도서관의 입력은 미검증입니다.

APK 요청 권한은 0개이며 인터넷 연결 없이 작동합니다. 입력 내용과 클립보드 이력을 수집하지 않습니다. [개인정보 안내](PRIVACY.md)

## 빌드

검증에 사용한 JDK 25와 Android SDK Platform 37과 Build Tools 36.0.0을 준비합니다. Android Studio에서 SDK를 지정하거나 `ANDROID_HOME`을 설정한 뒤 저장소 루트에서 실행합니다.

```sh
./gradlew testDebugUnitTest assembleDebug
./gradlew assembleRelease
```

Windows에서는 `gradlew.bat`를 사용합니다. Windows의 테스트 실행에는 영문 경로를 권장합니다. 개인 개발 키로 서명하는 디버그 결과물은 `app/build/outputs/apk/debug/`에 생성되며 시험 입력창이 포함됩니다. `app/build/outputs/apk/release/`의 일반 릴리스 빌드는 서명 전 APK이며 앱 목록에는 설정 화면만 노출됩니다. 직접 빌드한 APK는 자신의 키로 서명해야 설치할 수 있습니다. 공식 설치본 업데이트에는 공식 서명이 필요합니다.

## 라이선스와 크레딧

한글 조합에는 연필키보드의 Kotlin 파일 세 개를 원본 그대로 사용합니다. Android 입력 연결과 UI·터치 처리는 einkboard의 구현입니다. [원본 커밋](https://github.com/YEONFEEL96/yeonfeel-keyboard/tree/0ca6320df29d5bada2a3c29b7271046e66fe6710) · [제3자 고지](THIRD_PARTY_NOTICES.md) · [Apache License 2.0](LICENSE)
