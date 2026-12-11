FROM node:24-bookworm-slim AS build
WORKDIR /app

# Installing from the lockfile also allows Docker to reuse this layer on source changes.
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

FROM nginx:1.28-alpine
COPY nginx/default.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/ /usr/share/nginx/html/

# Compose uses the Alpine image's wget applet for its HTTP health check.
RUN command -v wget > /dev/null && nginx -t
EXPOSE 80
