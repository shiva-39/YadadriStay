#!/bin/bash
# setup-all.sh - One-click setup for all deployment values
# Run: chmod +x setup-all.sh && ./setup-all.sh

set -e

GREEN='\033[0;32m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m'

log() { echo -e "${BLUE}[INFO]${NC} $1"; }
success() { echo -e "${GREEN}[✓]${NC} $1"; }
warn() { echo -e "${YELLOW}[!]${NC} $1"; }
error() { echo -e "${RED}[✗]${NC} $1"; }

echo ""
echo "╔══════════════════════════════════════════════════════════════╗"
echo "║     Yadadri Stay - One-Click Setup Script                     ║"
echo "╚══════════════════════════════════════════════════════════════╝"
echo ""

# Check if .env already exists
if [ -f .env ]; then
    warn ".env already exists. Backup and overwrite? (y/N)"
    read -r confirm
    if [[ ! "$confirm" =~ ^[Yy]$ ]]; then
        echo "Aborted."
        exit 0
    fi
    cp .env .env.backup.$(date +%s)
fi

# ============================================================
# 1. MONGODB ATLAS
# ============================================================
echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "1️⃣  MONGODB ATLAS"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo ""
echo "📋 Steps:"
echo "   1. Go to: https://cloud.mongodb.com"
echo "   2. Create cluster (free M0 tier) or use existing"
echo "   3. Database Access → Add User → Username/Password"
echo "   3. Network Access → Add IP → 0.0.0.0/0 (allow all)"
echo "   4. Clusters → Connect → Drivers → Copy connection string"
echo ""
echo "🔗 Opening MongoDB Atlas..."
if command -v xdg-open &> /dev/null; then xdg-open "https://cloud.mongodb.com" 2>/dev/null; fi
if command -v open &> /dev/null; then open "https://cloud.mongodb.com" 2>/dev/null; fi
if command -v start &> /dev/null; then start "https://cloud.mongodb.com" 2>/dev/null; fi

echo ""
read -p "📋 Paste your MongoDB URI (mongodb+srv://...): " MONGODB_URI
while [[ -z "$MONGODB_URI" || ! "$MONGODB_URI" =~ ^mongodb\+srv:// ]]; do
    error "Invalid MongoDB URI. Must start with mongodb+srv://"
    read -p "📋 Paste your MongoDB URI: " MONGODB_URI
done
success "MongoDB URI saved"

# ============================================================
# 2. JWT SECRETS (Auto-generate)
# ============================================================
echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "2️⃣  JWT SECRETS (Auto-generating secure keys...)"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
JWT_SECRET=$(openssl rand -base64 32)
JWT_REFRESH_SECRET=$(openssl rand -base64 32)
success "JWT_SECRET generated"
success "JWT_REFRESH_SECRET generated"

# ============================================================
# 3. CLOUDINARY
# ============================================================
echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "3️⃣  CLOUDINARY (Image uploads)"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo ""
echo "📋 Steps:"
echo "   1. Go to: https://cloudinary.com/users/register/free"
echo "   2. Sign up (free tier: 25GB storage)"
echo "   3. Dashboard → Copy Cloud Name, API Key, API Secret"
echo ""
echo "🔗 Opening Cloudinary..."
if command -v xdg-open &> /dev/null; then xdg-open "https://cloudinary.com/users/register/free" 2>/dev/null; fi
if command -v open &> /dev/null; then open "https://cloudinary.com/users/register/free" 2>/dev/null; fi
if command -v start &> /dev/null; then start "https://cloudinary.com/users/register/free" 2>/dev/null; fi

read -p "☁️  Cloudinary Cloud Name: " CLOUDINARY_CLOUD_NAME
read -p "🔑 Cloudinary API Key: " CLOUDINARY_API_KEY
read -s -p "🔐 Cloudinary API Secret: " CLOUDINARY_API_SECRET
echo ""
while [[ -z "$CLOUDINARY_CLOUD_NAME" || -z "$CLOUDINARY_API_KEY" || -z "$CLOUDINARY_API_SECRET" ]]; do
    error "All Cloudinary fields required"
    read -p "☁️  Cloud Name: " CLOUDINARY_CLOUD_NAME
    read -p "🔑 API Key: " CLOUDINARY_API_KEY
    read -s -p "🔐 API Secret: " CLOUDINARY_API_SECRET
    echo ""
done
success "Cloudinary configured"

# ============================================================
# 4. VERCEL
# ============================================================
echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "4️⃣  VERCEL (Frontend hosting)"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo ""
echo "📋 Steps:"
echo "   1. Go to: https://vercel.com → Sign up with GitHub"
echo "   2. Install CLI: npm i -g vercel"
echo "   3. Login: vercel login"
echo ""
echo "🔗 Opening Vercel..."
if command -v xdg-open &> /dev/null; then xdg-open "https://vercel.com/signup" 2>/dev/null; fi
if command -v open &> /dev/null; then open "https://vercel.com/signup" 2>/dev/null; fi
if command -v start &> /dev/null; then start "https://vercel.com/signup" 2>/dev/null; fi

echo ""
read -p "🔑 Vercel Token (vercel tokens create): " VERCEL_TOKEN
read -p "🏢 Vercel Org ID (vercel inspect <url> --scope=team): " VERCEL_ORG_ID
read -p "📦 Customer Web Project ID: " VERCEL_PROJECT_ID_CUSTOMER
read -p "📦 Admin Web Project ID: " VERCEL_PROJECT_ID_ADMIN
read -p "📦 Owner Web Project ID: " VERCEL_PROJECT_ID_OWNER
read -p "🏢 Vercel Org ID: " VERCEL_ORG_ID

while [[ -z "$VERCEL_TOKEN" || -z "$VERCEL_ORG_ID" || -z "$VERCEL_PROJECT_ID_CUSTOMER" || -z "$VERCEL_PROJECT_ID_ADMIN" || -z "$VERCEL_PROJECT_ID_OWNER" ]]; do
    error "All Vercel fields required"
    read -p "🔑 Vercel Token: " VERCEL_TOKEN
    read -p "🏢 Org ID: " VERCEL_ORG_ID
    read -p "📦 Customer Project ID: " VERCEL_PROJECT_ID_CUSTOMER
    read -p "📦 Admin Project ID: " VERCEL_PROJECT_ID_ADMIN
    read -p "📦 Owner Project ID: " VERCEL_PROJECT_ID_OWNER
done
success "Vercel configured"

# ============================================================
# 5. RAILWAY
# ============================================================
echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "5️⃣  RAILWAY (Backend hosting)"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo ""
echo "📋 Steps:"
echo "   1. Go to: https://railway.app → Sign up with GitHub"
echo "   2. Install CLI: npm i -g @railway/cli"
echo "   3. Login: railway login"
echo "   4. Create project: railway init --name yadadri-stay-backend"
echo ""
echo "🔗 Opening Railway..."
if command -v xdg-open &> /dev/null; then xdg-open "https://railway.app" 2>/dev/null; fi
if command -v open &> /dev/null; then open "https://railway.app" 2>/dev/null; fi
if command -v start &> /dev/null; then start "https://railway.app" 2>/dev/null; fi

read -p "🔑 Railway Token (railway token): " RAILWAY_TOKEN
read -p "📦 Railway Project ID (from project settings): " RAILWAY_PROJECT_ID

while [[ -z "$RAILWAY_TOKEN" || -z "$RAILWAY_PROJECT_ID" ]]; do
    error "Both Railway fields required"
    read -p "🔑 Railway Token: " RAILWAY_TOKEN
    read -p "📦 Project ID: " RAILWAY_PROJECT_ID
done
success "Railway configured"

# ============================================================
# 6. WRITE .ENV FILE
# ============================================================
echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "💾 Writing .env file..."
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

cat > .env <<EOF
# Database
MONGODB_URI=$MONGODB_URI

# JWT
JWT_SECRET=$JWT_SECRET
JWT_REFRESH_SECRET=$JWT_REFRESH_SECRET

# Cloudinary
CLOUDINARY_CLOUD_NAME=$CLOUDINARY_CLOUD_NAME
CLOUDINARY_API_KEY=$CLOUDINARY_API_KEY
CLOUDINARY_API_SECRET=$CLOUDINARY_API_SECRET

# Vercel
VERCEL_TOKEN=$VERCEL_TOKEN
VERCEL_ORG_ID=$VERCEL_ORG_ID
VERCEL_PROJECT_ID_CUSTOMER=$VERCEL_PROJECT_ID_CUSTOMER
VERCEL_PROJECT_ID_ADMIN=$VERCEL_PROJECT_ID_ADMIN
VERCEL_PROJECT_ID_OWNER=$VERCEL_PROJECT_ID_OWNER
VERCEL_ORG_ID=$VERCEL_ORG_ID

# Railway
RAILWAY_TOKEN=$RAILWAY_TOKEN
RAILWAY_PROJECT_ID=$RAILWAY_PROJECT_ID

# App
NODE_ENV=production
PORT=5000
EOF

success ".env file created!"

# ============================================================
# 7. GITHUB SECRETS INSTRUCTIONS
# ============================================================
echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "📋 FINAL STEP: Add GitHub Secrets"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo ""
echo "Go to: https://github.com/shiva-39/YadadriStay/settings/secrets/actions"
echo "Click 'New repository secret' for each:"
echo ""
cat <<'EOF'
MONGODB_URI
JWT_SECRET
JWT_REFRESH_SECRET
CLOUDINARY_CLOUD_NAME
CLOUDINARY_API_KEY
CLOUDINARY_API_SECRET
VERCEL_TOKEN
VERCEL_ORG_ID
VERCEL_PROJECT_ID_CUSTOMER
VERCEL_PROJECT_ID_ADMIN
VERCEL_PROJECT_ID_OWNER
RAILWAY_TOKEN
RAILWAY_PROJECT_ID
EOF

echo ""
success "Setup complete! 🎉"
echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "🚀 NEXT: Run deployment"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo ""
echo "   ./deploy.sh \"https://your-railway-url.up.railway.app\""
echo ""
echo "Or push to GitHub and GitHub Actions will handle everything:"
echo "   git add . && git commit -m \"Deploy\" && git push origin master"
echo ""
echo "🎉 Done! Your Yadadri Stay is ready for production."