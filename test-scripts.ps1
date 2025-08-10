# Ticketing Service Rate Limiter Test Script

$ErrorActionPreference = "Continue"
$BASE_URL = "http://localhost:8080"
$USER_ID = "test-user-$(Get-Date -Format 'HHmmss')"

Write-Host "===============================================" -ForegroundColor Cyan
Write-Host "Ticketing Service Rate Limiter Test" -ForegroundColor Cyan
Write-Host "===============================================" -ForegroundColor Cyan
Write-Host "Base URL: $BASE_URL" -ForegroundColor Green
Write-Host "Test User ID: $USER_ID" -ForegroundColor Green
Write-Host ""

# 1. Health Check
Write-Host "1. Health Check..." -ForegroundColor Yellow
try {
    $healthResponse = Invoke-RestMethod -Uri "$BASE_URL/api/health" -Method GET -TimeoutSec 5
    Write-Host "SUCCESS: Health check passed" -ForegroundColor Green
    Write-Host "Status: $($healthResponse.status), Redis: $($healthResponse.redis)" -ForegroundColor Green
} catch {
    Write-Host "FAILED: Health check failed - $($_.Exception.Message)" -ForegroundColor Red
    Write-Host "Please make sure the application is running." -ForegroundColor Yellow
    exit 1
}
Write-Host ""

# 2. Initial Rate Limit Status
Write-Host "2. Initial Rate Limit Status..." -ForegroundColor Yellow
try {
    $headers = @{ "X-User-Id" = $USER_ID }
    $statusResponse = Invoke-RestMethod -Uri "$BASE_URL/api/tickets/rate-limit-status" -Method GET -Headers $headers
    Write-Host "SUCCESS: Rate limit status retrieved" -ForegroundColor Green
} catch {
    Write-Host "FAILED: Rate limit status check failed" -ForegroundColor Red
}
Write-Host ""

# 3. Normal Ticket Purchase Test (10 times)
Write-Host "3. Normal Ticket Purchase Test (10 times)..." -ForegroundColor Yellow
$successCount = 0
$failCount = 0

for ($i = 1; $i -le 10; $i++) {
    try {
        $headers = @{
            "X-User-Id" = $USER_ID
            "Content-Type" = "application/json"
        }
        $body = @{
            ticketId = "TICKET_001"
            quantity = 1
        } | ConvertTo-Json

        $response = Invoke-RestMethod -Uri "$BASE_URL/api/tickets/purchase" -Method POST -Headers $headers -Body $body
        Write-Host "Request $i : HTTP 200 SUCCESS" -ForegroundColor Green
        $successCount++
    } catch {
        $statusCode = $_.Exception.Response.StatusCode.value__
        if ($statusCode -eq 429) {
            Write-Host "Request $i : HTTP 429 RATE LIMITED" -ForegroundColor Yellow
            $failCount++
        } else {
            Write-Host "Request $i : HTTP $statusCode ERROR" -ForegroundColor Red
            $failCount++
        }
    }
    Start-Sleep -Milliseconds 500
}

Write-Host "First 10 requests result: Success $successCount, Failed $failCount" -ForegroundColor Cyan
Write-Host ""

# 4. Rate Limit Status Check Again
Write-Host "4. Rate Limit Status Check Again..." -ForegroundColor Yellow
try {
    $headers = @{ "X-User-Id" = $USER_ID }
    $statusResponse = Invoke-RestMethod -Uri "$BASE_URL/api/tickets/rate-limit-status" -Method GET -Headers $headers
    Write-Host "Current Status:" -ForegroundColor Green
    $statusResponse | ConvertTo-Json | Write-Host
} catch {
    Write-Host "FAILED: Status check failed" -ForegroundColor Red
}
Write-Host ""

# 5. Rate Limit Exceed Test (additional 10 times)
Write-Host "5. Rate Limit Exceed Test (additional 10 times)..." -ForegroundColor Yellow
$rateLimitHit = $false

for ($i = 11; $i -le 20; $i++) {
    try {
        $headers = @{
            "X-User-Id" = $USER_ID
            "Content-Type" = "application/json"
        }
        $body = @{
            ticketId = "TICKET_001"
            quantity = 1
        } | ConvertTo-Json

        $response = Invoke-RestMethod -Uri "$BASE_URL/api/tickets/purchase" -Method POST -Headers $headers -Body $body
        Write-Host "Request $i : HTTP 200 SUCCESS" -ForegroundColor Green
    } catch {
        $statusCode = $_.Exception.Response.StatusCode.value__
        if ($statusCode -eq 429) {
            Write-Host "Request $i : HTTP 429 RATE LIMITED" -ForegroundColor Yellow
            Write-Host "SUCCESS: Rate Limiter is working - Request blocked" -ForegroundColor Green
            $rateLimitHit = $true
            break
        } else {
            Write-Host "Request $i : HTTP $statusCode ERROR" -ForegroundColor Red
        }
    }
    Start-Sleep -Milliseconds 500
}

if (-not $rateLimitHit) {
    Write-Host "WARNING: Rate Limit did not work as expected." -ForegroundColor Yellow
}
Write-Host ""

# 6. Token Recovery Test
Write-Host "6. Token Recovery Test (30 seconds wait)..." -ForegroundColor Yellow
Write-Host "Waiting... (2 tokens per second refill)" -ForegroundColor Cyan

for ($i = 1; $i -le 30; $i++) {
    Write-Host "." -NoNewline -ForegroundColor Green
    Start-Sleep -Seconds 1
}
Write-Host ""

Write-Host "Retry after token recovery:" -ForegroundColor Cyan
try {
    $headers = @{
        "X-User-Id" = $USER_ID
        "Content-Type" = "application/json"
    }
    $body = @{
        ticketId = "TICKET_001"
        quantity = 1
    } | ConvertTo-Json

    $response = Invoke-RestMethod -Uri "$BASE_URL/api/tickets/purchase" -Method POST -Headers $headers -Body $body
    Write-Host "HTTP 200 - SUCCESS: Token recovery successful!" -ForegroundColor Green
} catch {
    $statusCode = $_.Exception.Response.StatusCode.value__
    if ($statusCode -eq 429) {
        Write-Host "HTTP 429 - FAILED: Token recovery failed" -ForegroundColor Red
    } else {
        Write-Host "HTTP $statusCode - FAILED: Other error" -ForegroundColor Red
    }
}
Write-Host ""

# 7. Load Test
Write-Host "7. Load Test (50 consecutive requests)..." -ForegroundColor Yellow
try {
    $loadTestUrl = "$BASE_URL/api/test/load-test?requestCount=50&userId=$USER_ID"
    $loadTestResponse = Invoke-RestMethod -Uri $loadTestUrl -Method POST
    Write-Host "Load Test Result:" -ForegroundColor Green
    Write-Host "Total: $($loadTestResponse.totalRequests), Success: $($loadTestResponse.successCount), Failed: $($loadTestResponse.failureCount)" -ForegroundColor Green
    Write-Host "Success Rate: $($loadTestResponse.successRate)%" -ForegroundColor Green
} catch {
    Write-Host "FAILED: Load test failed - $($_.Exception.Message)" -ForegroundColor Red
}
Write-Host ""

# 8. Final Status Check
Write-Host "8. Final Rate Limit Status..." -ForegroundColor Yellow
try {
    $headers = @{ "X-User-Id" = $USER_ID }
    $finalStatus = Invoke-RestMethod -Uri "$BASE_URL/api/tickets/rate-limit-status" -Method GET -Headers $headers
    Write-Host "Final Status:" -ForegroundColor Green
    $finalStatus | ConvertTo-Json | Write-Host
} catch {
    Write-Host "FAILED: Final status check failed" -ForegroundColor Red
}
Write-Host ""

# 9. Anonymous User Test (IP-based)
Write-Host "9. Anonymous User Test (IP-based Rate Limit)..." -ForegroundColor Yellow
$ipRateLimitHit = $false

for ($i = 1; $i -le 25; $i++) {
    try {
        $response = Invoke-RestMethod -Uri "$BASE_URL/api/test/rate-limit" -Method GET
        Write-Host "Anonymous request $i : HTTP 200" -ForegroundColor Green
    } catch {
        $statusCode = $_.Exception.Response.StatusCode.value__
        if ($statusCode -eq 429) {
            Write-Host "Anonymous request $i : HTTP 429" -ForegroundColor Yellow
            Write-Host "SUCCESS: IP-based Rate Limit is working" -ForegroundColor Green
            $ipRateLimitHit = $true
            break
        } else {
            Write-Host "Anonymous request $i : HTTP $statusCode" -ForegroundColor Red
        }
    }
    Start-Sleep -Milliseconds 200
}

if (-not $ipRateLimitHit) {
    Write-Host "WARNING: IP-based Rate Limit did not work as expected." -ForegroundColor Yellow
}
Write-Host ""

Write-Host "===============================================" -ForegroundColor Cyan
Write-Host "Test Completed" -ForegroundColor Cyan
Write-Host "===============================================" -ForegroundColor Cyan
Write-Host "Check if Rate Limiter is working properly:" -ForegroundColor White
Write-Host "- First 10 requests: Success (200)" -ForegroundColor Green
Write-Host "- 11th and after: Rate Limited (429)" -ForegroundColor Yellow
Write-Host "- After 30s wait: Success (200)" -ForegroundColor Green
Write-Host "- IP-based limit: 429 after 20+ requests" -ForegroundColor Yellow
Write-Host "===============================================" -ForegroundColor Cyan

Write-Host ""
Write-Host "Press any key to continue..." -ForegroundColor Gray
$null = Read-Host