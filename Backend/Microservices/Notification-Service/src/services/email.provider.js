import nodemailer from 'nodemailer';

export class EmailProvider {
  constructor(settings, transportFactory = nodemailer.createTransport) {
    this.settings = settings;
    this.transport = settings.host
      ? transportFactory({
          host: settings.host,
          port: settings.port,
          secure: settings.secure,
          auth: settings.username
            ? { user: settings.username, pass: settings.password }
            : undefined
        })
      : null;
  }

  isConfigured() {
    return Boolean(this.transport);
  }

  async send({ recipient, subject, text }) {
    if (!this.transport) {
      throw new Error('SMTP_NOT_CONFIGURED');
    }
    return this.transport.sendMail({
      from: this.settings.from,
      to: recipient,
      subject,
      text
    });
  }
}
