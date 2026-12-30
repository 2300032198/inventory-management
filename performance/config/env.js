export const CONFIG = {
  baseUrl: __ENV.BASE_URL || 'http://host.docker.internal:18080',
  email: __ENV.SF_EMAIL || '',
  password: __ENV.SF_PASSWORD || '',
};

export const THRESHOLDS = {
  readP95Ms: 150,
  writeP95Ms: 300,
  errorRateMax: 0.05,
};
