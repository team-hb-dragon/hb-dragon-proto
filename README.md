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

## ErrorCode 범위

| 범위 | 대상 |
|---|---|
| 1 ~ 9999 | 공통 |
| 10000 ~ 19999 | lobby |
| 20000 ~ 29999 | realtime |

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
