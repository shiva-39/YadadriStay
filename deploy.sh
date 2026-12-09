#!/bin/bash
# deploy.sh - Complete deployment script for Yadadri Stay
# Usage: ./deploy.sh [railway-url]

set -e  # Exit on error

RAILWAY_URL=${1:-"https://your-railway-url.up.railway.app"}

echo "🚀 Starting Yadadri Stay Deployment"
echo "===================================="
echo "Railway URL: $RAILWAY_URL"
echo ""

# Colors for output
GREEN='\033[0;32m'
BLUE='\033[0;34m'
RED='\033[0;31m'
NC='\033[0m' # No Color

log_info() { echo -e "${BLUE}[INFO]${NC} $1"; }
log_success() { echo -e "${GREEN}[SUCCESS]${NC} $1"; }
log_error() { echo -e "${RED}[ERROR]${NC} $1"; }

# Check prerequisites
check_prereqs() {
    log_info "Checking prerequisites..."
    
    for cmd in vercel railway git; do
        if ! command -v $cmd &> /dev/null; then
            log_error "$cmd not found. Please install it first."
            exit 1
        fi
    done
    log_success "All prerequisites found"
}

# Login to services
login_services() {
    log_info "Checking Vercel login..."
    if ! vercel whoami &> /dev/null; then
        log_info "Please login to Vercel..."
        vercel login
    fi
    
    log_info "Checking Railway login..."
    if ! railway whoami &> /dev/null; then
        log_info "Please login to Railway..."
        railway login
    fi
    log_success "Logged in to all services"
}

# Deploy backend to Railway
deploy_backend() {
    log_info "Deploying backend to Railway..."
    cd backend
    
    # Check if project exists
    if ! railway status &> /dev/null; then
        log_info "Creating new Railway project..."
        railway init --name yadadri-stay-backend
    fi
    
    # Set environment variables
    log_info "Setting environment variables..."
    railway variables set MONGODB_URI="$MONGODB_URI" \
        JWT_SECRET="$JWT_SECRET" \
        JWT_REFRESH_SECRET="$JWT_REFRESH_SECRET" \
        CLOUDINARY_CLOUD_NAME="$CLOUDINARY_CLOUD_NAME" \
        CLOUDINARY_API_KEY="$CLOUDINARY_API_KEY" \
        CLOUDINARY_API_SECRET="$CLOUDINARY_API_SECRET" \
        NODE_ENV=production \
        PORT=5000
    
    log_info "Deploying backend..."
    railway up --detach
    
    # Get the deployed URL
    RAILWAY_URL=$(railway domain | grep -E 'https://.*\.up\.railway\.app' | head -1)
    if [ -z "$RAILWAY_URL" ]; then
        log_error "Could not get Railway URL. Please check Railway dashboard."
        exit 1
    fi
    
    log_success "Backend deployed at: $RAILWAY_URL"
    cd ..
    echo "$RAILWAY_URL" > .railway-url
}

# Deploy frontend to Vercel
deploy_frontend() {
    local app_name=$1
    local root_dir=$2
    local project_name=$3
    
    log_info "Deploying $app_name..."
    cd "$root_dir"
    
    # Check if Vercel project exists
    if [ ! -f ".vercel/project.json" ]; then
        log_info "Linking Vercel project..."
        vercel link --project "$project_name" --scope personal --yes
    fi
    
    # Set environment variable
    vercel env add VITE_API_URL production <<< "$RAILWAY_URL/api" 2>/dev/null || true
    
    # Deploy
    log_info "Building and deploying..."
    vercel --prod --yes
    
    log_success "$app_name deployed!"
    cd ..
}

# Main deployment flow
main() {
    # Load environment variables
    if [ -f ".env" ]; then
        export $(cat .env | grep -v '^#' | xargs)
    fi
    
    # Check required env vars
    for var in MONGODB_URI JWT_SECRET JWT_REFRESH_SECRET CLOUDINARY_CLOUD_NAME CLOUDINARY_API_KEY CLOUDINARY_API_SECRET; do
        if [ -z "${!var}" ]; then
            log_error "Missing required environment variable: $var"
            exit 1
        fi
    done
    
    check_prereqs
    login_services
    
    # Deploy backend first
    deploy_backend
    
    # Read Railway URL
    RAILWAY_URL=$(cat .railway-url)
    log_info "Using Railway URL: $RAILWAY_URL"
    
    # Deploy all frontends
    deploy_frontend "customer-web" "customer-web" "yadadri-stay-customer"
    deploy_frontend "admin-web" "admin-web" "yadadri-stay-admin"
    deploy_frontend "owner-web" "owner-web" "yadadri-stay-owner"
    
    log_success "🎉 All deployments complete!"
    echo ""
    echo "🌐 Your applications:"
    echo "  Customer: https://yadadri-stay-customer.vercel.app"
    echo "  Admin:    https://yadadri-stay-admin.vercel.app"
    echo "  Owner:    https://yadadri-stay-owner.vercel.app"
    echo "  API:      $RAILWAY_URL/api"
}

main "$@"