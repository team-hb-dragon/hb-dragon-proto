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
