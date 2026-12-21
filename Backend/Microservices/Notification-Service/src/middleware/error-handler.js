import { AppError } from '../errors/app-error.js';

export function createErrorHandler(logger = console) {
  return function errorHandler(error, req, res, next) {
    if (res.headersSent) return next(error);

    if (error instanceof AppError) {
      return res.status(error.status).json({
        timestamp: new Date().toISOString(),
        status: error.status,
        code: error.code,
        message: error.message,
        path: req.originalUrl
      });
    }

    if (error instanceof SyntaxError && error.status === 400 && 'body' in error) {
      return res.status(400).json({
        timestamp: new Date().toISOString(),
        status: 400,
        code: 'INVALID_JSON',
        message: 'Le corps JSON est invalide.',
        path: req.originalUrl
      });
    }

    logger.error('Unhandled HTTP error', {
      path: req.originalUrl,
      errorName: error.name
    });
    return res.status(500).json({
      timestamp: new Date().toISOString(),
      status: 500,
      code: 'INTERNAL_ERROR',
      message: 'Une erreur interne est survenue.',
      path: req.originalUrl
    });
  };
}
