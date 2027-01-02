# hb-dragon-proto

hb-dragon 백엔드 · Unity 클라이언트가 공유하는 gRPC proto 정의.

## 구조

```
proto/hbdragon/{service}/v1/*.proto
```

| 항목 | 규칙 |
|---|---|
| proto package | `hbdragon.{service}.v1` |
| java_package | `com.hbdragon.proto.{service}.v1` |
| csharp_namespace | `HbDragon.Proto.{Service}.V1` |

## 규칙

| 항목 | 규칙 |
|---|---|
| package | `hbdragon.<service>.v1`. service = 도메인 단위 (`AuthService` · `ManifestService`), 파일 = 도메인당 1개 |
| common | 2개 이상 서비스가 쓰는 타입만 (`ErrorCode` · `ErrorDetail`) |
| 이름 | 요청 · 응답 = `<Rpc>Request` · `<Rpc>Response`. 시각 = `int64 *_unix_ms`. 단위 · 의미는 이름으로 |
| 주석 | 금지 (public 리포). 설명이 필요하면 이 README |
| 확장 | 늘어날 선택지 = `oneof` 로 미리 감쌈 (기존 필드를 나중에 oneof 로 옮기면 breaking) |
| 호환 | 필드 · enum 값 삭제 = `reserved`. 번호 · 타입 변경 금지. 구버전 앱이 부르는 RPC 삭제 금지 |
| 공개 시점 | 미공개 콘텐츠 메시지 = 출시 직전 추가 |
| 서버 내부 | 관리자 · 서버 간 RPC · 키 · 내부 주소 금지 |

## ErrorCode

- gRPC status = 전송 계층 그대로 사용 (재정의 · 중복 코드 금지). `ErrorCode` = status 만으로 클라 행동을 정할 수 없는 애플리케이션 사유만
- 범위 = 발생 위치 기준 가장 좁은 곳. 서비스 안 도메인당 100 대역

| 범위 | 대상 | 도메인 대역 |
|---|---|---|
| 1 ~ 9999 | 공통 (인증 · 세션 · 앱 버전) | — |
| 10000 ~ 19999 | lobby | auth `10000` · session `10100` · manifest `10200` · player `10300` · mail `10400` · world `10500` (예약, 코드 없음) |
| 20000 ~ 29999 | realtime | (할당 시 추가) |
| 30000 ~ 39999 | battle | (할당 시 추가) |

## 클라 메타데이터 헤더

| 헤더 | 값 |
|---|---|
| `authorization` | `Bearer <access_token>`. `AuthService` · `ManifestService` · `WorldService` 외 전부 (`RealtimeService` 포함) |
| `x-df-app-version` | `1.0.0` |
| `x-df-platform` | `ios` · `android` · `editor` |
| `x-df-proto-version` | 이 패키지 버전 `0.8.0`. 선택 (형식 오류 = `INVALID_ARGUMENT`), `SavePlayer` 필수, `CreateGuest` 필수 (없음 · 0.7.0 미만 = `FAILED_PRECONDITION` + `APP_VERSION_OUTDATED`). `RealtimeService` = 버전 강제 없음 |

## 에러 처리 (클라)

| 응답 | 의미 | 클라 처리 |
|---|---|---|
| trailer `x-df-error-bin` 있음 | 애플리케이션 에러 (`ErrorDetail`) | `code` 로 분기 (status 무관). `message` = 로그용, 표시 금지 |
| `UNAUTHENTICATED` (detail 없음) | 토큰 없음 · 무효 · 세션 만료 | 재로그인 (게스트 = 저장된 키로 자동) |
| `UNAUTHENTICATED` + `TOKEN_EXPIRED` | access 만료 | `Refresh` 후 재시도 |
| `SESSION_REPLACED` (인증 RPC · `Refresh` 공통) | 다른 기기 로그인 | 안내 후 타이틀. 자동 재로그인 금지 (기기 간 핑퐁). 사용자가 직접 로그인할 때만 재로그인 |
| `REFRESH_TOKEN_INVALID` (`Refresh`) | 세션 만료 · 탈취 의심 폐기 · 위조 | 재로그인 (게스트 = 저장된 키로 자동) |
| `FAILED_PRECONDITION` + `APP_VERSION_OUTDATED` | 최소 버전 미만 | 스토어 이동 |
| `INVALID_ARGUMENT` | 요청 형식 오류 (클라 버그) | 로그 · 재시도 X |
| `RESOURCE_EXHAUSTED` | 요청 한도 초과 | 백오프 후 재시도 |
| `UNAVAILABLE` · `DEADLINE_EXCEEDED` | 네트워크 · 서버 일시 장애 | 지수 백오프 재시도 |
| `INTERNAL` · 그 외 | 서버 오류 | 공통 오류 안내 |

## 인증 흐름

1. `GetClientManifest` → `update_required` 면 스토어 이동. `assets` 있음 = 원격 번들 위치 (`base_url` + `entry` = 진입 카탈로그), 없음 = 이 앱 버전에 배포된 원격 번들 없음 (앱 내장분만)
2. 게스트 키 없음 → `ListWorlds(country_code)` (게스트 키 없을 때만. 실패해도 계속, `recommended_world_id` 없이 진행) → `GetLoginNonce` → `SHA-256("{nonce}:{counter}")` 앞 `pow_difficulty` 비트가 0 인 `counter` 탐색 → `CreateGuest(placement)` → `guest_key` 즉시 저장 + `success` (로그인 완료, `created = true`) 사용. nonce = 1회용 (실패해도 소비)
   - `placement` = `country_code` (OS locale region, 못 얻으면 빈 값) + `recommended_world_id` ≠ 0 이면 `preferred_world_id`. 없음 = 국가 없음 · 자동 배정. 월드 사유 실패 없음
   - `CreateGuest` 실패 (`UNAVAILABLE` · `DEADLINE_EXCEEDED` 포함) = 같은 요청 재전송 금지 (nonce 소비 → `INVALID_PROOF_OF_WORK`). `GetLoginNonce` 부터 다시
   - 저장소 = iOS Keychain `kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly` (iCloud 동기화 · 백업 복원 X) · Android Keystore 암호화. 키 = 계정 자체 (유출 = 탈취)
3. 다음 실행 → `Login(guest_key)` → `TokenPair`
   - 가입 · 로그인 응답 `world` = 표시 서버. `world.name` 있음 = `{name.text}{name.number}` (`백호1`), 없음 = `{group_code}-{number}` (`KR-3`, `group_code` = 클라 현지화 키). `name.number` (이름 안 서버 번호) ≠ `number` (그룹 안 번호)
4. access 만료 (`TOKEN_EXPIRED`) → `Refresh`. 이전 refresh 는 30초 유예 후 무효. 세션 = 7일 미사용 또는 로그인 후 30일 경과 시 만료 → 재로그인
5. 인증이 필요한 모든 RPC · `Refresh` = 세션 확인. 다른 기기 로그인 시 기존 기기 = `SESSION_REPLACED` (백그라운드 복귀 = `TOKEN_EXPIRED` → `Refresh` 에서 받음)
6. 소셜 (예정): ID 토큰 요청 nonce = Google 은 `GetLoginNonce` 값 그대로, Apple 은 그 값의 SHA-256 hex. 미구현 동안 `AUTH_PROVIDER_UNAVAILABLE`

## 로컬 생성

```bash
./scripts/generate.sh
```

백엔드는 `local.properties` 의 `proto.local=true` 로 이 리포 소스를 `includeBuild` 참조.

## 배포

`v{major}.{minor}.{patch}` 태그 push 시에만 배포 (`.github/workflows/publish.yml`).

1. buf lint + 직전 릴리스 태그 대비 breaking 검사. 실패 = 배포 중단
2. Maven `com.hbdragon:hb-dragon-proto` → GitHub Packages
3. NuGet `HbDragon.Proto` → GitHub Packages

```bash
git tag v0.1.0 && git push origin v0.1.0
```

필드 · enum 값 삭제 시 `reserved` 필수. 구버전 앱이 호출하는 RPC 삭제 금지.
