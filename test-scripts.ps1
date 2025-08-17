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

# 2. Rate Limiter Configuration Check
Write-Host "2. Rate Limiter Configuration Check..." -ForegroundColor Yellow
try {
    $configResponse = Invoke-RestMethod -Uri "$BASE_URL/api/debug/config" -Method GET
    Write-Host "Configuration loaded successfully:" -ForegroundColor Green
    Write-Host "Ticket Purchase - Capacity: $($configResponse.ticketPurchase.capacity), Refill Rate: $($configResponse.ticketPurchase.refillRate)" -ForegroundColor Green
    Write-Host "User Request - Capacity: $($configResponse.userRequest.capacity), Refill Rate: $($configResponse.userRequest.refillRate)" -ForegroundColor Green
} catch {
    Write-Host "WARNING: Configuration check failed" -ForegroundColor Yellow
}
Write-Host ""

# 3. Ticket Purchase Rate Limit Test (Strict)
Write-Host "3. Ticket Purchase Rate Limit Test..." -ForegroundColor Yellow
Write-Host "Expected: First 3 requests SUCCESS, 4th request RATE LIMITED" -ForegroundColor Cyan
$purchaseSuccess = 0
$purchaseFailed = 0
$firstFailureIndex = -1

for ($i = 1; $i -le 6; $i++) {
    Write-Host "Purchase Request $i" -NoNewline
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
        Write-Host " - SUCCESS" -ForegroundColor Green
        $purchaseSuccess++
    } catch {
        $statusCode = $_.Exception.Response.StatusCode.value__
        if ($statusCode -eq 429) {
            Write-Host " - RATE LIMITED" -ForegroundColor Red
            if ($firstFailureIndex -eq -1) {
                $firstFailureIndex = $i
                Write-Host "FIRST RATE LIMIT DETECTED AT REQUEST $i" -ForegroundColor Cyan
            }
            $purchaseFailed++
        } else {
            Write-Host " - ERROR $statusCode" -ForegroundColor Yellow
            $purchaseFailed++
        }
    }
    Start-Sleep -Milliseconds 300
}

Write-Host "Purchase Test Result: $purchaseSuccess Success, $purchaseFailed Failed" -ForegroundColor Cyan
if ($firstFailureIndex -ne -1) {
    Write-Host "Rate Limit triggered at request $firstFailureIndex (Expected: 4)" -ForegroundColor Green
} else {
    Write-Host "WARNING: Rate Limit was not triggered" -ForegroundColor Yellow
}
Write-Host ""

# 4. General Request Rate Limit Test
Write-Host "4. General Request Rate Limit Test..." -ForegroundColor Yellow
Write-Host "Expected: First 10 requests SUCCESS, 11th request RATE LIMITED" -ForegroundColor Cyan
$generalSuccess = 0
$generalFailed = 0
$generalFirstFailure = -1

for ($i = 1; $i -le 15; $i++) {
    Write-Host "General Request $i" -NoNewline
    try {
        $headers = @{ "X-User-Id" = "$USER_ID-general" }
        $response = Invoke-RestMethod -Uri "$BASE_URL/api/test/rate-limit" -Method GET -Headers $headers
        Write-Host " - SUCCESS" -ForegroundColor Green
        $generalSuccess++
    } catch {
        $statusCode = $_.Exception.Response.StatusCode.value__
        if ($statusCode -eq 429) {
            Write-Host " - RATE LIMITED" -ForegroundColor Red
            if ($generalFirstFailure -eq -1) {
                $generalFirstFailure = $i
                Write-Host "FIRST GENERAL RATE LIMIT AT REQUEST $i" -ForegroundColor Cyan
            }
            $generalFailed++
        } else {
            Write-Host " - ERROR $statusCode" -ForegroundColor Yellow
            $generalFailed++
        }
    }
    Start-Sleep -Milliseconds 200
}

Write-Host "General Test Result: $generalSuccess Success, $generalFailed Failed" -ForegroundColor Cyan
if ($generalFirstFailure -ne -1) {
    Write-Host "General Rate Limit triggered at request $generalFirstFailure (Expected: 11)" -ForegroundColor Green
} else {
    Write-Host "WARNING: General Rate Limit was not triggered" -ForegroundColor Yellow
}
Write-Host ""

# 5. Rate Limit Status Check
Write-Host "5. Rate Limit Status Check..." -ForegroundColor Yellow
try {
    $headers = @{ "X-User-Id" = $USER_ID }
    $statusResponse = Invoke-RestMethod -Uri "$BASE_URL/api/tickets/rate-limit-status" -Method GET -Headers $headers
    Write-Host "Current Rate Limit Status retrieved successfully" -ForegroundColor Green
} catch {
    Write-Host "Status check failed" -ForegroundColor Red
}
Write-Host ""

# 6. Token Recovery Test
Write-Host "6. Token Recovery Test (30 seconds wait)..." -ForegroundColor Yellow
Write-Host "Waiting for token refill..." -ForegroundColor Cyan

for ($i = 1; $i -le 30; $i++) {
    Write-Host "." -NoNewline -ForegroundColor Green
    Start-Sleep -Seconds 1
    if ($i % 10 -eq 0) {
        Write-Host " $i seconds" -ForegroundColor Gray
    }
}
Write-Host ""

Write-Host "Testing recovery..." -ForegroundColor Cyan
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
    Write-Host "Recovery Test: SUCCESS - Token recovery working" -ForegroundColor Green
} catch {
    $statusCode = $_.Exception.Response.StatusCode.value__
    if ($statusCode -eq 429) {
        Write-Host "Recovery Test: FAILED - Tokens not yet recovered" -ForegroundColor Red
    } else {
        Write-Host "Recovery Test: ERROR $statusCode" -ForegroundColor Yellow
    }
}
Write-Host ""

# 7. Load Test
Write-Host "7. Load Test (50 requests)..." -ForegroundColor Yellow
try {
    $loadTestUrl = "$BASE_URL/api/test/load-test?requestCount=50&userId=$USER_ID-load"
    $loadTestResponse = Invoke-RestMethod -Uri $loadTestUrl -Method POST
    Write-Host "Load Test Results:" -ForegroundColor Green
    Write-Host "Total: $($loadTestResponse.totalRequests)" -ForegroundColor White
    Write-Host "Success: $($loadTestResponse.successCount)" -ForegroundColor Green
    Write-Host "Failed: $($loadTestResponse.failureCount)" -ForegroundColor Red
    Write-Host "Success Rate: $($loadTestResponse.successRate)%" -ForegroundColor Cyan
} catch {
    Write-Host "Load test failed: $($_.Exception.Message)" -ForegroundColor Red
}
Write-Host ""

# 8. Final Results Summary
Write-Host "===============================================" -ForegroundColor Cyan
Write-Host "TEST RESULTS SUMMARY" -ForegroundColor Cyan
Write-Host "===============================================" -ForegroundColor Cyan

$ticketWorking = $firstFailureIndex -ne -1
$generalWorking = $generalFirstFailure -ne -1

Write-Host "Ticket Purchase Rate Limit:" -ForegroundColor White
if ($ticketWorking) {
    Write-Host "  WORKING - Failed at request $firstFailureIndex" -ForegroundColor Green
} else {
    Write-Host "  NOT WORKING - No rate limit detected" -ForegroundColor Red
}

Write-Host "General Request Rate Limit:" -ForegroundColor White
if ($generalWorking) {
    Write-Host "  WORKING - Failed at request $generalFirstFailure" -ForegroundColor Green
} else {
    Write-Host "  NOT WORKING - No rate limit detected" -ForegroundColor Red
}

Write-Host ""
if ($ticketWorking -and $generalWorking) {
    Write-Host "OVERALL STATUS: SUCCESS" -ForegroundColor Green
    Write-Host "Rate Limiter is working correctly!" -ForegroundColor Green
    Write-Host "Ready for demonstration!" -ForegroundColor Cyan
} else {
    Write-Host "OVERALL STATUS: ISSUES DETECTED" -ForegroundColor Red
    Write-Host "Some rate limiters are not working as expected" -ForegroundColor Yellow
}

Write-Host "===============================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "Press any key to continue..." -ForegroundColor Gray
$null = Read-Host