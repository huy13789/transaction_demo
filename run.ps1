$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
$MavenVersion = "3.9.6"
$MavenDir = Join-Path $PSScriptRoot ".maven"
$MavenZip = Join-Path $PSScriptRoot "apache-maven-$MavenVersion-bin.zip"
$MvnPath = Join-Path $MavenDir "apache-maven-$MavenVersion\bin\mvn.cmd"

if (-not (Test-Path $MvnPath)) {
    Write-Host "Local Maven not found. Downloading Apache Maven $MavenVersion..." -ForegroundColor Cyan
    $Url = "https://archive.apache.org/dist/maven/maven-3/$MavenVersion/binaries/apache-maven-$MavenVersion-bin.zip"
    
    # Download
    Invoke-WebRequest -Uri $Url -OutFile $MavenZip
    
    Write-Host "Extracting Maven..." -ForegroundColor Cyan
    if (-not (Test-Path $MavenDir)) {
        New-Item -ItemType Directory -Path $MavenDir | Out-Null
    }
    
    # Extract
    Expand-Archive -Path $MavenZip -DestinationPath $MavenDir -Force
    
    # Clean up zip
    Remove-Item $MavenZip -Force
    Write-Host "Successfully configured local Maven." -ForegroundColor Green
}

Write-Host "Compiling and packaging all Microservices..." -ForegroundColor Green
& $MvnPath clean package -DskipTests

if ($LASTEXITCODE -ne 0) {
    Write-Host "Project compilation error! Please check." -ForegroundColor Red
    exit 1
}

Write-Host "Launching all microservices concurrently..." -ForegroundColor Green

# Start Sender Service (Port 8081)
Write-Host "-> Launching sender-service (Port 8081)..." -ForegroundColor Cyan
Start-Process java -ArgumentList "-jar sender-service/target/sender-service-0.0.1-SNAPSHOT.jar" -NoNewWindow -RedirectStandardOutput "sender.log" -RedirectStandardError "sender_err.log"

# Start Receiver Service (Port 8082)
Write-Host "-> Launching receiver-service (Port 8082)..." -ForegroundColor Cyan
Start-Process java -ArgumentList "-jar receiver-service/target/receiver-service-0.0.1-SNAPSHOT.jar" -NoNewWindow -RedirectStandardOutput "receiver.log" -RedirectStandardError "receiver_err.log"

# Start Coordinator Service & Embedded Kafka (Port 8080 & 9092)
Write-Host "-> Launching coordinator-service (Port 8080, Embedded Kafka Port 9092)..." -ForegroundColor Cyan
Start-Process java -ArgumentList "-jar coordinator-service/target/coordinator-service-0.0.1-SNAPSHOT.jar" -NoNewWindow -RedirectStandardOutput "coordinator.log" -RedirectStandardError "coordinator_err.log"

Write-Host "All services are launching in separate windows!" -ForegroundColor Green
Write-Host "Please visit http://localhost:8080 to use the Dashboard." -ForegroundColor Yellow
