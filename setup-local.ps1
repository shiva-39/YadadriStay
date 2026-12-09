# Yadadri Stay - Local Development Setup
# Run this in PowerShell as Administrator

Write-Host "=== Yadadri Stay Local Setup ===" -ForegroundColor Cyan

# Check prerequisites
Write-Host "Checking prerequisites..." -ForegroundColor Yellow
$nodeVersion = node --version 2>$null
if (!$nodeVersion) { Write-Host "ERROR: Node.js not installed. Install from nodejs.org" -ForegroundColor Red; exit 1 }
Write-Host "Node.js: $nodeVersion" -ForegroundColor Green

# 1. Setup Backend
Write-Host "`n=== Setting up Backend ===" -ForegroundColor Cyan
cd E:\YadadriStay\backend

if (-not (Test-Path "node_modules")) {
    Write-Host "Installing backend dependencies..." -ForegroundColor Yellow
    npm install
} else {
    Write-Host "Backend dependencies already installed" -ForegroundColor Green
}

# Create .env if not exists
if (-not (Test-Path ".env")) {
    Write-Host "Creating backend .env..." -ForegroundColor Yellow
    @"
MONGODB_URI=mongodb+srv://<username>:<password>@<cluster>.mongodb.net/yadadristay
JWT_SECRET=your-super-secret-jwt-key-change-in-production
PORT=5000
NODE_ENV=development
CLOUDINARY_CLOUD_NAME=
CLOUDINARY_API_KEY=
CLOUDINARY_API_SECRET=
UPI_QR_CODE_URL=
ADVANCE_PERCENTAGE=20
CHECKIN_TIME=12:00
CHECKOUT_TIME=11:00
"@ | Out-File -Encoding utf8 .env
    Write-Host "Created .env - EDIT IT with your MongoDB Atlas URI!" -ForegroundColor Red
} else {
    Write-Host "Backend .env exists" -ForegroundColor Green
}

# 2. Setup Admin Web
Write-Host "`n=== Setting up Admin Dashboard ===" -ForegroundColor Cyan
cd E:\YadadriStay\admin-web

if (-not (Test-Path "node_modules")) {
    Write-Host "Installing admin-web dependencies..." -ForegroundColor Yellow
    npm install
} else {
    Write-Host "Admin-web dependencies already installed" -ForegroundColor Green
}

if (-not (Test-Path ".env")) {
    Write-Host "Creating admin-web .env..." -ForegroundColor Yellow
    "VITE_API_URL=http://localhost:5000/api" | Out-File -Encoding utf8 .env
}

# 3. Setup Owner Web
Write-Host "`n=== Setting up Owner Dashboard ===" -ForegroundColor Cyan
cd E:\YadadriStay\owner-web

if (-not (Test-Path "node_modules")) {
    Write-Host "Installing owner-web dependencies..." -ForegroundColor Yellow
    npm install
} else {
    Write-Host "Owner-web dependencies already installed" -ForegroundColor Green
}

if (-not (Test-Path ".env")) {
    Write-Host "Creating owner-web .env..." -ForegroundColor Yellow
    "VITE_API_URL=http://localhost:5000/api" | Out-File -Encoding utf8 .env
}

Write-Host "`n=== SETUP COMPLETE ===" -ForegroundColor Green
Write-Host "`nNext steps:" -ForegroundColor Yellow
Write-Host "1. EDIT E:\YadadriStay\backend\.env with your MongoDB Atlas connection string" -ForegroundColor Cyan
Write-Host "2. Run backend:     cd E:\YadadriStay\backend; npm run seed; npm start" -ForegroundColor Cyan
Write-Host "3. Run admin web:   cd E:\YadadriStay\admin-web; npm run dev" -ForegroundColor Cyan
Write-Host "4. Run owner web:   cd E:\YadadriStay\owner-web; npm run dev" -ForegroundColor Cyan
Write-Host "5. Update Android:  Edit android-app/core/src/main/java/com/yadadristay/data/api/ApiClient.kt" -ForegroundColor Cyan
Write-Host "   BASE_URL = \"http://10.0.2.2:5000/api/\"  (for Android emulator)" -ForegroundColor Cyan
Write-Host "   BASE_URL = \"http://YOUR_LAN_IP:5000/api/\" (for physical device)" -ForegroundColor Cyan