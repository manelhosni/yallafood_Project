import { networkInterfaces } from 'node:os';

function getAdvertisedIp() {
  const configured = process.env.EUREKA_INSTANCE_IP;
  if (configured) return configured;

  const interfaces = Object.values(networkInterfaces()).flat();
  return interfaces.find((networkInterface) =>
    networkInterface.family === 'IPv4' && !networkInterface.internal
  )?.address ?? '127.0.0.1';
}

export function startEurekaRegistration({
  settings,
  port,
  logger = console,
  fetchImpl = fetch,
  heartbeatIntervalMs = 30_000
}) {
  if (!settings.enabled) {
    return { stop: async () => {}, status: () => 'DISABLED' };
  }

  const serverUrl = settings.serverUrl.replace(/\/+$/, '');
  const hostname = settings.hostname || 'localhost';
  const app = settings.app;
  const instanceId = `${app}:${hostname}:${port}`;
  const instance = {
    app,
    instanceId,
    hostName: hostname,
    ipAddr: settings.ipAddress ?? getAdvertisedIp(),
    status: 'UP',
    port: { '$': port, '@enabled': true },
    vipAddress: app.toLowerCase(),
    secureVipAddress: app.toLowerCase(),
    homePageUrl: `http://${hostname}:${port}/`,
    statusPageUrl: `http://${hostname}:${port}/actuator/health`,
    healthCheckUrl: `http://${hostname}:${port}/actuator/health`,
    dataCenterInfo: {
      '@class': 'com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo',
      name: 'MyOwn'
    }
  };
  let state = 'STARTING';
  let stopped = false;
  let timer = null;
  let retryDelay = 1000;

  async function register() {
    try {
      const response = await fetchImpl(
        `${serverUrl}/apps/${encodeURIComponent(app)}`,
        {
          method: 'POST',
          headers: { 'content-type': 'application/json', accept: 'application/json' },
          body: JSON.stringify({ instance }),
          signal: AbortSignal.timeout(5000)
        }
      );
      if (!response.ok) throw new Error(`Eureka registration returned ${response.status}.`);
      state = 'UP';
      retryDelay = 1000;
      logger.info('Registered with Eureka', { app, instanceId });
      scheduleHeartbeat();
    } catch (error) {
      state = 'RETRYING';
      logger.warn('Eureka registration unavailable', { errorName: error.name, retryDelay });
      scheduleRetry();
    }
  }

  async function heartbeat() {
    try {
      const response = await fetchImpl(
        `${serverUrl}/apps/${encodeURIComponent(app)}/${encodeURIComponent(instanceId)}`,
        { method: 'PUT', headers: { accept: 'application/json' }, signal: AbortSignal.timeout(5000) }
      );
      if (response.status === 404) {
        await register();
        return;
      }
      if (!response.ok) throw new Error(`Eureka heartbeat returned ${response.status}.`);
      state = 'UP';
      scheduleHeartbeat();
    } catch (error) {
      state = 'RETRYING';
      logger.warn('Eureka heartbeat failed', { errorName: error.name });
      scheduleRetry();
    }
  }

  function scheduleHeartbeat() {
    if (!stopped) {
      timer = setTimeout(() => void heartbeat(), heartbeatIntervalMs);
      timer.unref?.();
    }
  }

  function scheduleRetry() {
    if (!stopped) {
      timer = setTimeout(() => void register(), retryDelay);
      timer.unref?.();
      retryDelay = Math.min(retryDelay * 2, 30_000);
    }
  }

  const ready = register();

  return {
    status: () => state,
    ready,
    stop: async () => {
      stopped = true;
      if (timer) clearTimeout(timer);
      if (state === 'UP') {
        try {
          await fetchImpl(
            `${serverUrl}/apps/${encodeURIComponent(app)}/${encodeURIComponent(instanceId)}`,
            { method: 'DELETE', signal: AbortSignal.timeout(5000) }
          );
        } catch (error) {
          logger.warn('Eureka deregistration failed', { errorName: error.name });
        }
      }
      state = 'STOPPED';
    }
  };
}
