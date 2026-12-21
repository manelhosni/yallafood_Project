import { HttpErrorResponse } from '@angular/common/http';

export function httpErrorMessage(error: unknown, fallback: string): string {
  if (!(error instanceof HttpErrorResponse)) return fallback;

  const body = error.error;
  if (typeof body === 'string' && body.trim()) return body;
  if (body && typeof body === 'object') {
    const message = body['detail'] ?? body['message'] ?? body['title'];
    if (typeof message === 'string' && message.trim()) return message;
  }

  switch (error.status) {
    case 0:
      return 'API Gateway est momentanément inaccessible.';
    case 401:
      return 'Votre session a expiré. Reconnectez-vous pour continuer.';
    case 403:
      return 'Vous n’êtes pas autorisé à effectuer cette action.';
    case 404:
      return 'La ressource demandée est introuvable.';
    case 409:
      return 'Cette action est incompatible avec l’état actuel de la commande.';
    default:
      return `${fallback} (HTTP ${error.status}).`;
  }
}
