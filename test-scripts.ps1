# 초간단 티켓팅 서비스 테스트

$BASE_URL = "http://localhost:8080"

Write-Host "===========================================" -ForegroundColor Cyan
Write-Host "티켓팅 서비스 초간단 테스트" -ForegroundColor Cyan
Write-Host "===========================================" -ForegroundColor Cyan
Write-Host ""

# 1. 헬스체크
Write-Host "1. 헬스체크..." -ForegroundColor Yellow
try {
    $health = Invoke-RestMethod -Uri "$BASE_URL/api/health"
    Write-Host "✅ 서버 상태: $($health.status)" -ForegroundColor Green
    Write-Host "✅ Redis 상태: $($health.redis)" -ForegroundColor Green
} catch {
    Write-Host "❌ 서버가 실행되지 않았습니다!" -ForegroundColor Red
    Write-Host "mvnw.cmd spring-boot:run 으로 서버를 시작해주세요." -ForegroundColor Yellow
    exit
}
Write-Host ""

# 2. 티켓 목록 조회
Write-Host "2. 티켓 목록 조회..." -ForegroundColor Yellow
try {
    $headers = @{ "X-User-Id" = "testuser" }
    $tickets = Invoke-RestMethod -Uri "$BASE_URL/api/tickets" -Headers $headers
    Write-Host "✅ 티켓 조회 성공" -ForegroundColor Green
} catch {
    Write-Host "❌ 티켓 조회 실패" -ForegroundColor Red
}
Write-Host ""

# 3. 연속 티켓 구매 테스트 (Rate Limit 확인)
Write-Host "3. 연속 티켓 구매 테스트..." -ForegroundColor Yellow
$successCount = 0
$rateLimitCount = 0

for ($i = 1; $i -le 15; $i++) {
    try {
        $headers = @{
            "X-User-Id" = "testuser"
            "Content-Type" = "application/json"
        }
        $body = '{"ticketId": "TICKET_001", "quantity": 1}'

        $result = Invoke-RestMethod -Uri "$BASE_URL/api/tickets/purchase" -Method POST -Headers $headers -Body $body
        Write-Host "요청 $i : ✅ 구매 성공" -ForegroundColor Green
        $successCount++
    } catch {
        $statusCode = $_.Exception.Response.StatusCode.value__
        if ($statusCode -eq 429) {
            Write-Host "요청 $i : ⚠️ Rate Limit (429)" -ForegroundColor Yellow
            $rateLimitCount++
            if ($rateLimitCount -eq 1) {
                Write-Host "🎯 Rate Limiter 정상 작동!" -ForegroundColor Cyan
            }
        } else {
            Write-Host "요청 $i : ❌ 오류 ($statusCode)" -ForegroundColor Red
        }
    }
    Start-Sleep -Milliseconds 300
}

Write-Host ""
Write-Host "===========================================" -ForegroundColor Cyan
Write-Host "테스트 결과 요약" -ForegroundColor Cyan
Write-Host "===========================================" -ForegroundColor Cyan
Write-Host "✅ 성공한 요청: $successCount 개" -ForegroundColor Green
Write-Host "⚠️ Rate Limit: $rateLimitCount 개" -ForegroundColor Yellow

if ($successCount -gt 0 -and $rateLimitCount -gt 0) {
    Write-Host ""
    Write-Host "🎉 Rate Limiter가 정상적으로 작동합니다!" -ForegroundColor Green
    Write-Host "- 처음 몇 번은 성공 (토큰 사용)" -ForegroundColor White
    Write-Host "- 이후 요청은 Rate Limit 발동" -ForegroundColor White
} elseif ($successCount -gt 0) {
    Write-Host ""
    Write-Host "⚠️ Rate Limit이 작동하지 않았을 수 있습니다." -ForegroundColor Yellow
} else {
    Write-Host ""
    Write-Host "❌ 모든 요청이 실패했습니다." -ForegroundColor Red
}

Write-Host "===========================================" -ForegroundColor Cyan
Write-Host ""
Read-Host "엔터를 눌러 종료"