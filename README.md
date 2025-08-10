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
> - 🎯 정상 요청 처리 (첫 10번)
> - ⚠️ Rate Limit 발동 (11번째부터 429 응답)
> - 🔄 토큰 회복 후 재요청 성공
> - 📊 실시간 모니터링 화면

[![Rate Limiter](https://img.shields.io/badge/▶️_테스트_영상-보기-red?style=for-the-badge)](https://drive.google.com/file/d/1PS9ELjieZBnQ-BtZRtY_QW4-lq0X54R5/view?usp=sharing)


## 🚀 주요 특징

### 🎯 Token Bucket 알고리즘
- **버스트 트래픽 허용**: 쌓인 토큰으로 일시적 급증 처리 가능
- **Redis + Lua 스크립트**: 원자적 연산으로 Race Condition 방지
- **분산 환경 지원**: 여러 인스턴스에서 일관된 Rate Limiting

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
🎫 티켓 구매: 10개 용량, 초당 2개 보충 (엄격한 제한)
👤 사용자 요청: 50개 용량, 초당 10개 보충 (여유로운 제한)  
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
- **curl** 또는 **PowerShell** (테스트용)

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

## 🧪 API 테스트

### 자동 테스트 스크립트 (권장)

```powershell
# PowerShell 종합 테스트
.\test-scripts.ps1
```

<p align="center">
  <img src="https://github.com/user-attachments/assets/56fea652-5627-492a-a50b-65a329525530" width="32%" />
  <img src="https://github.com/user-attachments/assets/9d66ffb9-567b-441b-a634-b7737bf71334" width="32%" />
  <img src="https://github.com/user-attachments/assets/ba4150da-a97d-4eb2-b95e-664048b8d23a" width="32%" />
</p>

<details>
<summary><h3> 수동 API 테스트 </h3></summary>

#### 1. 헬스체크
```bash
curl http://localhost:8080/api/health
# 예상 응답: {"status":"UP","redis":"UP","timestamp":...}
```

<img height="400" alt="image" src="https://github.com/user-attachments/assets/73f226a0-e2c5-4a8e-b91c-c1c2990e1394" />

#### 2. 티켓 목록 조회
```bash
curl -Headers @{"X-User-Id" = "user123"} http://localhost:8080/api/tickets
```

<img height="400" alt="image" src="https://github.com/user-attachments/assets/b9823864-a99f-496a-bbc7-7051f020dde1" />

#### 3. 티켓 구매 (Rate Limit 적용)
```bash
curl -Method POST -Headers @{"Content-Type"="application/json"; "X-User-Id"="user123"} -Body '{"ticketId": "TICKET_001", "quantity": 1}' http://localhost:8080/api/tickets/purchase
```

<img height="400" alt="image" src="https://github.com/user-attachments/assets/ad74e6f5-4fae-4f6c-a39d-75aaaca326bd" />

#### 4. Rate Limit 상태 확인
```bash
curl -Headers @{"X-User-Id" = "user123"} http://localhost:8080/api/tickets/rate-limit-status
```

<img height="400" alt="image" src="https://github.com/user-attachments/assets/b9163d26-571b-49c5-995b-521ff447b4c0" />

#### 5. 부하 테스트 (Windows)
```powershell
# PowerShell에서 연속 요청
1..20 | ForEach-Object {
    curl -Headers @{"X-User-Id" = "user123"} http://localhost:8080/api/test/rate-limit
    Write-Host "Request $_ completed"
}
```

<img height="800" alt="image" src="https://github.com/user-attachments/assets/dd0b06f9-f624-4a18-8319-f97ebf586637" />

</details>

## 📊 API 엔드포인트

### 비즈니스 API
| Method | Endpoint | 설명 | Rate Limit |
|--------|----------|------|------------|
| GET | `/api/tickets` | 티켓 목록 조회 | 일반 (50/min) |
| POST | `/api/tickets/purchase` | 티켓 구매 | 엄격 (10/min) |
| GET | `/api/tickets/rate-limit-status` | Rate Limit 상태 | 일반 (50/min) |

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
    capacity: 10        # 버킷 용량 (토큰 최대 개수)
    refill-rate: 2      # 초당 토큰 보충 개수
    window-seconds: 60  # 윈도우 크기 (초)
  user-request:
    capacity: 50        # 일반 사용자 요청
    refill-rate: 10     # 초당 10개 토큰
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

### Redis 데이터 구조별 활용

| 알고리즘 | Redis 자료구조 | 저장 데이터 | 주요 명령어 |
|---------|--------------|------------|------------|
| **Token Bucket** | Hash | tokens, lastRefill | HMSET, HGET |
| Leaky Bucket | List | request queue | LPUSH, RPOP |
| Fixed Window | String | counter | INCR, EXPIRE |
| Sliding Window Log | Sorted Set | timestamp logs | ZADD, ZREMRANGEBYSCORE |

<details>
<summary><h2> 📊 모니터링 </h2></summary>

#### Rate Limit 상태 확인

```bash
# 특정 사용자의 버킷 상태
curl http://localhost:8080/api/test/bucket-status/user123

# Rate Limit 설정값 확인  
curl http://localhost:8080/api/debug/config

# 부하 테스트 실행
curl -X POST "http://localhost:8080/api/test/load-test?requestCount=30&userId=user123"
```

#### Spring Boot Actuator

```bash
# 애플리케이션 정보
curl http://localhost:8080/actuator/info

# 메트릭 확인
curl http://localhost:8080/actuator/metrics

# 상세 헬스체크
curl http://localhost:8081/actuator/health
```

#### Redis 직접 모니터링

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
</details>

---

<details>
<summary><h2> 🔥 Rate Limit 시나리오 </h2></summary>

```bash
# 공통 변수 설정
$BaseUrl = "http://localhost:8080"
$PurchaseUrl = "$BaseUrl/api/tickets/purchase"
$PurchaseBody = '{"ticketId": "TICKET_001", "quantity": 1}'
```

### 시나리오 1: 정상 사용자

```bash
# 10개 토큰으로 시작, 초당 2개씩 보충
# 처음 10번은 모두 성공
1..10 | ForEach-Object {
    $headers = @{"X-User-Id" = "normal-user"; "Content-Type" = "application/json"}
    curl -Method POST -Headers $headers -Body $PurchaseBody -Uri $PurchaseUrl > $null
    Write-Host "[OK] Request $_ completed"
}
```
<img height="400" alt="image" src="https://github.com/user-attachments/assets/1a30ca06-e581-484b-9c9e-adae8c5cf751" />

### 시나리오 2: 급격한 트래픽 (콘서트 티켓 오픈)

```bash
1..20 | ForEach-Object {
    $headers = @{"X-User-Id" = "heavy-user"; "Content-Type" = "application/json"}
    try {
        # -ErrorAction Stop 을 추가하여 실패 시 catch 블록으로 넘김
        $response = curl -Method POST -Headers $headers -Body $PurchaseBody -Uri $PurchaseUrl -ErrorAction Stop
        Write-Host "[OK] Request $_ : HTTP $($response.StatusCode)" -ForegroundColor Green
    } catch {
        # 실패 시 예외 정보에서 실제 상태 코드를 추출
        $statusCode = $_.Exception.Response.StatusCode.value__
        Write-Host "[FAIL] Request $_ : HTTP $statusCode" -ForegroundColor Yellow
    }
}
```

<img height="400" alt="image" src="https://github.com/user-attachments/assets/75ea1bca-f5e9-4774-936d-146b7a34b1f6" />

### 시나리오 3: 토큰 회복 확인

```bash
# 1단계: 토큰 소진
$loadTestHeaders = @{"X-User-Id" = "recovery-user"}
curl -Method POST -Headers $loadTestHeaders -Uri "$BaseUrl/api/test/load-test?requestCount=15"

# 2단계: 30초 대기 (2개/초 * 30초 = 60개 토큰 충전)
Start-Sleep -Seconds 30

# 3단계: 다시 요청 시도
$recoveryHeaders = @{"X-User-Id" = "recovery-user"; "Content-Type" = "application/json"}
curl -Method POST -Headers $recoveryHeaders -Body $PurchaseBody -Uri $PurchaseUrl
```

<img height="400" alt="image" src="https://github.com/user-attachments/assets/9de6cdee-1c98-4df2-8b13-e975708c9bca" />
<img height="400" alt="image" src="https://github.com/user-attachments/assets/252fcdeb-887b-4d5a-a901-8f9dcdc11421" />

### 시나리오 4: 다중 사용자 동시 테스트

```powershell
# PowerShell 병렬 실행
1..5 | ForEach-Object {
    $userId = "sequential-user$_"

    1..15 | ForEach-Object {
        $headers = @{"X-User-Id" = $userId; "Content-Type" = "application/json"}
        $body = '{"ticketId": "TICKET_001", "quantity": 1}'
        $url = "http://localhost:8080/api/tickets/purchase"

        try {
            Invoke-WebRequest -Method POST -Headers $headers -Body $body -Uri $url > $null
        } catch {
            # 에러 발생 시 조용히 처리
        }
    }
    Write-Host "Sequential task for $userId completed."
}
```

<img height="100" alt="image" src="https://github.com/user-attachments/assets/7993a28f-8b73-4b85-a07c-380414b299de" />

</details>

---

<details>
<summary><h2> 🚨 문제 해결 </h2></summary>

### Redis 연결 문제
```bash
# Redis 컨테이너 상태 확인
docker ps | grep redis

# Redis 로그 확인
docker logs ticketing-redis

# Redis 재시작
docker restart ticketing-redis

# 포트 사용 확인
netstat -an | grep :6379
```

### Rate Limit 동작하지 않는 경우
```bash
# 1단계: 설정값 확인
curl http://localhost:8080/api/debug/config

# 2단계: Redis 데이터 확인
docker exec -it ticketing-redis redis-cli
> KEYS token_bucket:*
> HGETALL token_bucket:ticket_purchase:user123

# 3단계: 애플리케이션 로그 확인
docker logs ticketing-service | grep "Rate"
```

### 포트 충돌 문제
```bash
# 포트 사용 프로세스 확인 (Windows)
netstat -ano | findstr :8080

# 프로세스 종료 (Windows)
taskkill /PID <PID> /F

# 포트 사용 프로세스 확인 (Linux/Mac)
lsof -i :8080
```

</details>

---

## 📈 성능 고려사항

### Redis 최적화
- **연결 풀링**: 최대 10개 연결로 효율적인 관리
- **Lua 스크립트 캐싱**: 스크립트 재컴파일 방지
- **TTL 설정**: 자동 메모리 정리 (1시간)
- **파이프라이닝**: 네트워크 왕복 최소화

### 애플리케이션 성능
- **비동기 로깅**: 성능 영향 최소화
- **인터셉터 최적화**: Health check 등 불필요한 경로 제외
- **예외 처리**: Fail Open으로 서비스 연속성 보장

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
- [Spring Boot 3.x Migration Guide](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-3.0-Migration-Guide)
- [Rate Limiting Patterns](https://cloud.google.com/architecture/rate-limiting-strategies-techniques)