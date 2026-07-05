# =========================================================
# ReleaseFlow frontend - production static site
# Multi-stage: build with Node, serve with Nginx (SPA-aware)
# =========================================================

# ---------- Build stage ----------------------------------
FROM node:22-alpine AS build
WORKDIR /app

# Optional Railway-supplied override for the API URL. Falls back to whatever is
# in .env.production. Declared as a build arg so it's available during `npm run build`.
ARG VITE_API_BASE_URL
ENV VITE_API_BASE_URL=${VITE_API_BASE_URL}

# Install dependencies first to leverage Docker layer cache
COPY package*.json ./
RUN npm ci --no-audit --no-fund

# Build the SPA. Vite reads .env.production + any VITE_* env vars from the build env.
COPY . .
RUN npm run build

# ---------- Runtime stage --------------------------------
FROM nginx:1.27-alpine AS runtime

# Copy built SPA into nginx's web root
COPY --from=build /app/dist /usr/share/nginx/html

# nginx:alpine processes any /etc/nginx/templates/*.template at container start
# and writes the result to /etc/nginx/conf.d/. We use this to inject $PORT.
COPY nginx.conf /etc/nginx/templates/default.conf.template

# Default for local docker runs; Railway overrides via $PORT.
ENV PORT=8080
EXPOSE 8080

# nginx:alpine's docker-entrypoint.sh handles envsubst + nginx -g 'daemon off;'
