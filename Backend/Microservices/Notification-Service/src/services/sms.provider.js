export class SmsProvider {
  isConfigured() {
    return false;
  }

  async send() {
    throw new Error('SMS_PROVIDER_NOT_CONFIGURED');
  }
}
