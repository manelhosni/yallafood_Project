FROM node:24-alpine
WORKDIR /app
COPY package*.json ./
RUN npm ci --omit=dev
COPY src ./src
EXPOSE 8088
USER node
HEALTHCHECK --interval=10s --timeout=3s --start-period=45s --retries=12 \
    CMD node -e "fetch('http://127.0.0.1:8088/actuator/health').then(r=>process.exit(r.ok?0:1)).catch(()=>process.exit(1))"
CMD ["npm", "start"]
