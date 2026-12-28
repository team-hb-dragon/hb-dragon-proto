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

- 코드마다 `grpc_status` 옵션 필수 (서버가 읽어 gRPC status 로 변환)
- 범위 = 발생 위치 기준 가장 좁은 곳. 서비스 안 도메인당 100 대역

| 범위 | 대상 | 도메인 대역 |
|---|---|---|
| 1 ~ 9999 | 공통 (인터셉터 · 토큰 · 공통 검증 · 내부) | — |
| 10000 ~ 19999 | lobby | auth `10000` · session `10100` · manifest `10200` · player `10300` |
| 20000 ~ 29999 | realtime | (할당 시 추가) |
| 30000 ~ 39999 | battle | (할당 시 추가) |

## 클라 메타데이터 헤더

| 헤더 | 값 |
|---|---|
| `authorization` | `Bearer <access_token>`. `AuthService` · `ManifestService` 외 전부 |
| `x-df-app-version` | `1.0.0` |
| `x-df-platform` | `ios` · `android` · `editor` |

## 에러

- gRPC status + trailer `x-df-error-bin` = `hbdragon.common.v1.ErrorDetail` 직렬화
- `TOKEN_EXPIRED` = `Refresh` 후 재시도. `UNAUTHENTICATED` · `REFRESH_TOKEN_INVALID` · `SESSION_REPLACED` = 재로그인

## 인증 흐름

1. `GetClientManifest` → `update_required` 면 스토어 이동
2. 게스트 키 없음 → `GetLoginNonce` → `SHA-256("{nonce}:{counter}")` 앞 `pow_difficulty` 비트가 0 인 `counter` 탐색 → `CreateGuest` → `guest_key` 를 Keychain / Keystore 저장. nonce = 1회용 (실패해도 소비)
3. `Login(guest_key)` → `TokenPair`
4. access 만료 (`TOKEN_EXPIRED`) → `Refresh`. 이전 refresh 는 30초 유예 후 무효
5. 소셜 (예정): ID 토큰 요청 nonce = Google 은 `GetLoginNonce` 값 그대로, Apple 은 그 값의 SHA-256 hex. 미구현 동안 `AUTH_PROVIDER_UNAVAILABLE`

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
