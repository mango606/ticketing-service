# 🎫 티켓팅 서비스

**Spring Boot 3.x 기반의 티켓팅 서비스**로, **Token Bucket 알고리즘**을 사용한 분산 Rate Limiter를 구현했습니다.

![Java](https://img.shields.io/badge/Java-17-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.0-brightgreen)
![Redis](https://img.shields.io/badge/Redis-7.0-red)
![Docker](https://img.shields.io/badge/Docker-Compose-blue)

## 📺 테스트 영상

> **실제 동작 확인하기**
>
> 아래 영상에서 Rate Limiter가 실제로 동작하는 모습을 확인할 수 있습니다.
> - 🎫 티켓 구매 테스트: 3번 성공 → 4번째에서 RATE LIMITED 발생
> - 👤 일반 요청 테스트: 10번 성공 → 11번째에서 RATE LIMITED 발생
> - ⏰ 토큰 회복 테스트: 30초 대기 후 SUCCESS로 자동 복구
> - 📊 로드 테스트: 50개 요청 중 10개 성공 (20% 성공률)

[![Rate Limiter](https://img.shields.io/badge/▶️_테스트_영상-보기-red?style=for-the-badge)](https://drive.google.com/file/d/1DLEzJ2gwE_PWXlbBBrnCmrfUVj86kAqh/view?usp=sharing)

### 실제 테스트 결과
```
티켓 구매 테스트 (용량: 3개)
├── Request 1-3: SUCCESS ✅
└── Request 4: RATE LIMITED ❌ (차단)

일반 요청 테스트 (용량: 10개) 
├── Request 1-10: SUCCESS ✅
└── Request 11: RATE LIMITED ❌ (차단)

토큰 회복 테스트
└── 30초 후: SUCCESS ✅ (토큰 자동 보충)
```

## 🚀 주요 특징

### 🎯 Token Bucket 알고리즘
- **버스트 트래픽 허용**: 쌓인 토큰으로 일시적 급증 처리 가능
- **Redis + Lua 스크립트**: 원자적 연산으로 Race Condition 방지
- **분산 환경 지원**: 여러 인스턴스에서 일관된 Rate Limiting
- **Fail Closed 전략**: 시스템 오류 시 안전한 차단으로 보안 강화

### 📊 Rate Limiter 알고리즘별 특성 비교

| 알고리즘 | 정확도 | 메모리 사용량 | 구현 복잡도 | 버스트 허용 | 주요 용도 |
|---------|--------|--------------|------------|------------|----------|
| **Token Bucket** | 높음 | 중간 | 중간 | ⭐⭐⭐ | 일반 API, 사용자 요청 |
| Leaky Bucket | 높음 | 높음 | 높음 | ⭐ | 안정적 처리 필요 API |
| Fixed Window | 낮음 | 낮음 | 낮음 | ⭐⭐ | 간단한 제한, 대용량 |
| Sliding Window Log | 매우 높음 | 매우 높음 | 높음 | ⭐⭐ | 정확한 제한 필요 |

> 📖 티켓팅 서비스의 **트래픽 급증**과 **서비스 과부하**로 인한 **사용자 경험**을 고려하여 Token Bucket 알고리즘을 선택했습니다.

### 🏗️ 시스템 아키텍처

<img width="760" height="600" alt="시스템 아키텍처" src="https://github.com/user-attachments/assets/deabee54-1385-41d8-bef1-014f39122200" />

### 📊 3단계 Rate Limiting 전략

```
🎫 티켓 구매: 3개 용량, 초당 1개 보충 (엄격한 제한)
👤 사용자 요청: 10개 용량, 초당 2개 보충 (여유로운 제한)  
🌐 IP 기반: 20개 용량, 초당 5개 보충 (익명 사용자)
```

## 📋 기술 스택

| 구분 | 기술 | 버전 | 용도 |
|------|------|------|------|
| **Backend** | Spring Boot | 3.2.0 | 메인 프레임워크 |
| **Language** | Java | 17 | 개발 언어 |
| **Cache** | Redis | 7.0 | Token Bucket 저장소 |
| **Algorithm** | Token Bucket | - | Rate Limiting 알고리즘 |
| **Script** | Lua | - | 원자적 연산 |
| **Build** | Maven | 3.9+ | 의존성 관리 |
| **Container** | Docker | Latest | 컨테이너화 |

## 📋 사전 요구사항

- **Java 17+**
- **Docker & Docker Compose**
- **IntelliJ IDEA** (권장)
- **PowerShell** (테스트용)

## 🔧 실행 방법

### 1. 프로젝트 클론 및 설정

```bash
# 프로젝트 클론
git clone https://github.com/mango606/ticketing-service.git
cd ticketing-service
```

### 2. Docker로 실행 (권장)

```bash
# 모든 서비스 한번에 실행
docker-compose up -d

# 로그 확인
docker-compose logs -f ticketing-app

# 상태 확인
docker-compose ps
```

### 3. 로컬 개발 환경

```bash
# 1단계: Redis 먼저 실행
docker run -d -p 6379:6379 --name ticketing-redis redis:7-alpine

# 2단계: Spring Boot 애플리케이션 실행
./mvnw spring-boot:run

# 또는 IntelliJ에서 TicketingServiceApplication 실행
```

## 🧪 Rate Limiter 테스트

### 자동 테스트 스크립트

```powershell
# PowerShell 종합 테스트
.\test-scripts.ps1
```

<details>
<summary><h3> 수동 API 테스트 </h3></summary>

#### 1. 헬스체크
```powershell
curl http://localhost:8080/api/health
# 예상 응답: {"status":"UP","redis":"UP","timestamp":...}
```

#### 2. Rate Limiter 설정 확인
```powershell
curl http://localhost:8080/api/debug/config
# 예상 응답: {"ticketPurchase":{"capacity":3,"refillRate":1},...}
```

#### 3. 티켓 구매 (Rate Limit 적용)
```powershell
curl -Method POST -Headers @{"Content-Type"="application/json"; "X-User-Id"="user123"} -Body '{"ticketId": "TICKET_001", "quantity": 1}' http://localhost:8080/api/tickets/purchase
```

#### 4. Rate Limit 상태 확인
```powershell
curl -Headers @{"X-User-Id" = "user123"} http://localhost:8080/api/tickets/rate-limit-status
```

#### 5. 연속 요청 테스트
```powershell
# 5번 연속 요청으로 Rate Limit 확인
for ($i=1; $i -le 5; $i++) {
    curl -Method POST -Headers @{"X-User-Id"="test$i"; "Content-Type"="application/json"} -Body '{"ticketId":"TICKET_001","quantity":1}' http://localhost:8080/api/tickets/purchase
    Write-Host "Request $i completed"
}
```

</details>

## 📊 API 엔드포인트

### 비즈니스 API
| Method | Endpoint | 설명 | Rate Limit |
|--------|----------|------|------------|
| GET | `/api/tickets` | 티켓 목록 조회 | 일반 (10/min) |
| POST | `/api/tickets/purchase` | 티켓 구매 | 엄격 (3/min) |
| GET | `/api/tickets/rate-limit-status` | Rate Limit 상태 | 일반 (10/min) |

### 모니터링 API
| Method | Endpoint | 설명 |
|--------|----------|------|
| GET | `/api/health` | 서비스 헬스체크 |
| GET | `/api/info` | 애플리케이션 정보 |
| GET | `/api/debug/config` | Rate Limit 설정 확인 |
| GET | `/actuator/health` | Spring Actuator 헬스체크 |

### 테스트 API
| Method | Endpoint | 설명 |
|--------|----------|------|
| GET | `/api/test/rate-limit` | Rate Limit 테스트 |
| POST | `/api/test/load-test` | 부하 테스트 |
| GET | `/api/test/bucket-status/{userId}` | 버킷 상태 조회 |

## ⚙️ Rate Limit 설정

### application.yml 설정

```yaml
rate-limiter:
  ticket-purchase:
    capacity: 3         # 버킷 용량 (토큰 최대 개수)
    refill-rate: 1      # 초당 토큰 보충 개수
    window-seconds: 60  # 윈도우 크기 (초)
  user-request:
    capacity: 10        # 일반 사용자 요청
    refill-rate: 2      # 초당 2개 토큰
    window-seconds: 60

spring:
  data:
    redis:
      url: redis://localhost:6379
      timeout: 2000ms
      lettuce:
        pool:
          max-active: 10
          max-idle: 10
          min-idle: 1
```

### Token Bucket 계산 예시

#### **티켓 구매 시나리오**
```
설정: 용량 3개, 초당 1개 보충

초기 상태: [🪙🪙🪙] (3개 토큰)
Request 1: [🪙🪙🪙] → [🪙🪙] ✅ SUCCESS
Request 2: [🪙🪙] → [🪙] ✅ SUCCESS  
Request 3: [🪙] → [] ✅ SUCCESS
Request 4: [] → [] ❌ RATE LIMITED

30초 후: [] + (30초 × 1개/초) → [🪙🪙🪙] (복구)
```

### Redis 데이터 구조별 활용

| 알고리즘 | Redis 자료구조 | 저장 데이터 | 주요 명령어 |
|---------|--------------|------------|------------|
| **Token Bucket** | Hash | tokens, lastRefill | HMSET, HGET |
| Leaky Bucket | List | request queue | LPUSH, RPOP |
| Fixed Window | String | counter | INCR, EXPIRE |
| Sliding Window Log | Sorted Set | timestamp logs | ZADD, ZREMRANGEBYSCORE |

## 📊 모니터링

### Rate Limit 상태 확인

```powershell
# 특정 사용자의 버킷 상태
curl http://localhost:8080/api/test/bucket-status/user123

# Rate Limit 설정값 확인  
curl http://localhost:8080/api/debug/config

# 부하 테스트 실행
curl -Method POST "http://localhost:8080/api/test/load-test?requestCount=30&userId=user123"
```

### Spring Boot Actuator

```powershell
# 애플리케이션 정보
curl http://localhost:8080/actuator/info

# 상세 헬스체크
curl http://localhost:8081/actuator/health
```

### Redis 직접 모니터링

```bash
# Redis CLI 접속
docker exec -it ticketing-redis redis-cli

# 모든 Token Bucket 키 조회
127.0.0.1:6379> KEYS token_bucket:*

# 특정 사용자 버킷 상태 확인
127.0.0.1:6379> HGETALL token_bucket:ticket_purchase:user123

# 실시간 모니터링
127.0.0.1:6379> MONITOR
```

## 🔥 Rate Limit 시나리오

### 시나리오 1: 정상 사용자 (티켓 구매)

```powershell
# 3개 토큰으로 시작, 초당 1개씩 보충
# 처음 3번은 모두 성공, 4번째부터 차단
for ($i=1; $i -le 5; $i++) {
    curl -Method POST -Headers @{"X-User-Id"="normal-user"; "Content-Type"="application/json"} -Body '{"ticketId":"TICKET_001","quantity":1}' http://localhost:8080/api/tickets/purchase
    Write-Host "Request $i completed"
}
```

**예상 결과:**
```
Request 1-3: SUCCESS ✅
Request 4-5: RATE LIMITED ❌
```

### 시나리오 2: 급격한 트래픽 (일반 요청)

```powershell
# 10개 토큰으로 시작, 초당 2개씩 보충
for ($i=1; $i -le 15; $i++) {
    curl -Headers @{"X-User-Id"="heavy-user"} http://localhost:8080/api/test/rate-limit
    Write-Host "Request $i completed"
}
```

**예상 결과:**
```
Request 1-10: SUCCESS ✅
Request 11-15: RATE LIMITED ❌
```

### 시나리오 3: 토큰 회복 확인

```powershell
# 1단계: 토큰 소진
curl -Method POST http://localhost:8080/api/test/load-test?requestCount=5&userId=recovery-user

# 2단계: 30초 대기 (1개/초 × 30초 = 30개 토큰 충전, 최대 3개)
Start-Sleep -Seconds 30

# 3단계: 다시 요청 시도
curl -Method POST -Headers @{"X-User-Id"="recovery-user"; "Content-Type"="application/json"} -Body '{"ticketId":"TICKET_001","quantity":1}' http://localhost:8080/api/tickets/purchase
```

**예상 결과:**
```
Load Test: 3 Success, 2 Failed
30초 후: SUCCESS ✅ (토큰 회복)
```

## 📈 성능 고려사항

### Redis 최적화
- **연결 풀링**: 최대 10개 연결로 효율적인 관리
- **Lua 스크립트 캐싱**: 스크립트 재컴파일 방지
- **TTL 설정**: 자동 메모리 정리 (1시간)
- **파이프라이닝**: 네트워크 왕복 최소화

### 애플리케이션 성능
- **비동기 로깅**: 성능 영향 최소화
- **인터셉터 최적화**: Health check 등 불필요한 경로 제외
- **예외 처리**: Fail Closed로 시스템 보안 강화
- **백업 Rate Limiter**: Redis 장애 시 in-memory 카운터 사용

### 예상 성능 지표
- **동시 사용자**: 1,000명+
- **초당 요청**: 500+ TPS
- **응답 시간**: 50ms 이하
- **Redis 메모리**: 사용자당 약 100B

## 🏆 상황별 알고리즘 선택 가이드

| 상황 | 추천 알고리즘 | 이유 |
|------|-------------|------|
| **일반적인 웹 API** | Token Bucket | 버스트 트래픽 허용, 좋은 사용자 경험 |
| **결제/주문 등 중요 API** | Leaky Bucket | 안정적인 처리율, 시스템 보호 |
| **대용량 트래픽** | Fixed Window | 간단한 구현, 낮은 오버헤드 |
| **정확한 제한 필요** | Sliding Window Log | 가장 정확한 제한, SLA 보장 |

## 🎪 실제 티켓팅 시나리오 예상

### 콘서트 티켓 오픈 시나리오
```
🎵 상황: IU 콘서트 티켓 오픈 (오후 8시 정각)
📊 트래픽: 초당 10,000+ 요청 급증
🛡️ 대응: Token Bucket이 버스트 허용하면서 시스템 보호
✅ 결과: 안정적 서비스 유지 + 공정한 기회 제공

실제 동작:
- 처음 3번 클릭: 즉시 처리 (버스트 허용)
- 4번째부터: "잠시만 기다려주세요" 메시지
- 1분 후: 다시 3번의 기회 제공
```

### 지속적인 새로고침 시나리오
```
🔄 상황: 사용자들의 지속적인 페이지 새로고침
📊 트래픽: 일정한 고부하 트래픽
🛡️ 대응: 토큰 소진 후 Rate Limit 발동
✅ 결과: 서버 과부하 방지 + 자동 복구
```

## 📚 참고 자료

- [Token Bucket Algorithm](https://en.wikipedia.org/wiki/Token_bucket)
- [Spring Boot 3.x Documentation](https://docs.spring.io/spring-boot/docs/current/reference/htmlsingle/)
- [Redis Lua Scripting](https://redis.io/docs/interact/programmability/lua-api/)
- [가상면접 사례로 배우는 대규모 시스템 설계 기초](https://www.yes24.com/Product/Goods/102819435)