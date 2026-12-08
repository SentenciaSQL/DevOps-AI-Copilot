FROM node:24-alpine
WORKDIR /app
RUN apk add --no-cache wget bind-tools
COPY package.json ./
RUN npm install
COPY . .
RUN chmod +x /app/docker-entrypoint.sh
EXPOSE 4200
ENTRYPOINT ["/app/docker-entrypoint.sh"]
